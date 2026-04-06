package cl.metacontrol.codelco.acl.loadFile;

import cl.metacontrol.codelco.domain.RegisterDocumentRequest;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64InputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathFactory;
import java.io.InputStream;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class AconexLargeFileRegisterService {

    @Value("${aconex.base-url}")
    private String baseUrl;

    @Value("${aconex.project-id}")
    private String projectId;

    private static final String BOUNDARY = "aconex_large_boundary";
    private static final int MAX_POLLING_ATTEMPTS = 70;
    private static final int POLLING_INTERVAL_MS = 3000;

    private HttpClient getUnsafeHttpClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return null; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            return HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .connectTimeout(Duration.ofMinutes(20))
                    .build();
        } catch (Exception e) {
            log.error("Error al crear el HttpClient inseguro: {}", e.getMessage());
            throw new RuntimeException("Error al crear el HttpClient inseguro", e);
        }
    }



    public JobStatusResponse registerLargeFile(
            String token,
            RegisterDocumentRequest request,
            InputStream fileStream,
            String filename
    ) throws Exception {

        String url = String.format("%s/api/projects/%s/register?asyncLargeFileRegister=true", baseUrl, request.getProyectNo());
        HttpRequest.BodyPublisher bodyPublisher = buildStreamingMultipart(request, fileStream, filename);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofHours(2))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/mixed; boundary=" + BOUNDARY)
                .header("Transfer-Encoding", "chunked")
                .header("Accept", "application/xml")
                .POST(bodyPublisher)
                .build();

        HttpClient client = getUnsafeHttpClient();
        log.info("Iniciando carga de archivo grande a Aconex: {}", filename);

        HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 202 && response.statusCode() != 200) {
            log.error("Error en respuesta inicial de Aconex: {} - {}", response.statusCode(), response.body());
            throw new RuntimeException("Error en Aconex (Status " + response.statusCode() + "): " + response.body());
        }

        String jobId = extractJobId(response.body());
        log.info("Archivo recibido por Aconex. JobId asignado: {}. Iniciando seguimiento de estado...", jobId);

        // Iniciamos el bucle de espera (Polling)
        return pollForCompletion(token, jobId,request.getProyectNo());
    }

    private JobStatusResponse pollForCompletion(String token, String jobId,Long projectNo) throws Exception {
        int attempts = 0;
        JobStatusResponse lastStatus;

        while (attempts < MAX_POLLING_ATTEMPTS) {
            lastStatus = checkJobStatus(token, jobId,projectNo);

            log.info("Consultando Job {}: Estado actual = {}", jobId, lastStatus.getStatus());

            if (lastStatus.isDone()) {
                log.info("El Job {} ha finalizado con exito. EntityId: {}", jobId, lastStatus.getEntityId());
                return lastStatus;
            }

            if (lastStatus.isFailed()) {
                log.error("El Job {} ha fallado. Detalles: {}", jobId, lastStatus.getErrorDetails());
                return lastStatus;
            }

            attempts++;
            if (attempts < MAX_POLLING_ATTEMPTS) {
                log.debug("Esperando {}ms para el siguiente intento ({} de {})", POLLING_INTERVAL_MS, attempts, MAX_POLLING_ATTEMPTS);
                Thread.sleep(POLLING_INTERVAL_MS);
            }
        }

        log.warn("Se alcanzo el maximo de reintentos para el Job {}", jobId);
        JobStatusResponse timeoutResponse = new JobStatusResponse();
        timeoutResponse.setJobId(jobId);
        timeoutResponse.setStatus("TIMEOUT_REACHED");
        return timeoutResponse;
    }

    public JobStatusResponse checkJobStatus(String token, String jobId,Long projectNo) throws Exception {
        String url = String.format("%s/api/projects/%s/backgroundJob/status/%s",
                baseUrl, projectNo, jobId);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/xml")
                .GET()
                .build();

        HttpClient client = getUnsafeHttpClient();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        return parseJobStatus(response.body());
    }

    private JobStatusResponse parseJobStatus(String xml) {
        JobStatusResponse res = new JobStatusResponse();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            XPath xpath = XPathFactory.newInstance().newXPath();

            res.setJobId(xpath.evaluate("//*[translate(local-name(), 'ABCDEFGHIKLMNOPQRSTUVWXYZ', 'abcdefghiklmnopqrstuvwxyz')='jobid']", doc));
            res.setStatus(xpath.evaluate("//*[translate(local-name(), 'ABCDEFGHIKLMNOPQRSTUVWXYZ', 'abcdefghiklmnopqrstuvwxyz')='status']", doc));
            res.setEntityId(xpath.evaluate("//*[translate(local-name(), 'ABCDEFGHIKLMNOPQRSTUVWXYZ', 'abcdefghiklmnopqrstuvwxyz')='entityid']", doc));
            res.setErrorDetails(xpath.evaluate("//*[translate(local-name(), 'ABCDEFGHIKLMNOPQRSTUVWXYZ', 'abcdefghiklmnopqrstuvwxyz')='errordetails']", doc));

            return res;
        } catch (Exception e) {
            log.error("Error al parsear XML de estatus: {}", xml);
            throw new RuntimeException("Error parseando respuesta de estatus", e);
        }
    }

    private String extractJobId(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            XPath xpath = XPathFactory.newInstance().newXPath();
            // Soporta tanto <JobId> como <jobid>
            return xpath.evaluate("//*[translate(local-name(), 'JOBID', 'jobid')='jobid']", doc);
        } catch (Exception e) {
            log.error("Error al extraer JobId del XML: {}", xml);
            throw new RuntimeException("No se pudo parsear el JobId del XML", e);
        }
    }

    private HttpRequest.BodyPublisher buildStreamingMultipart(
            RegisterDocumentRequest request,
            InputStream fileStream,
            String filename
    ) {
        var metadataPart = buildMetadataPart(request);
        var fileHeaderPart = buildFileHeaderPart(filename);
        InputStream base64Stream = new Base64InputStream(fileStream, true, 0, null);

        return HttpRequest.BodyPublishers.concat(
                HttpRequest.BodyPublishers.ofString(metadataPart),
                HttpRequest.BodyPublishers.ofString(fileHeaderPart),
                HttpRequest.BodyPublishers.ofInputStream(() -> base64Stream),
                HttpRequest.BodyPublishers.ofString("\n\n--" + BOUNDARY + "--")
        );
    }

    private String buildMetadataPart(RegisterDocumentRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("--").append(BOUNDARY).append("\n\n");
        sb.append("<Document>\n");
        sb.append("  <DocumentNumber>")
                .append(request.getDocumentNumber()).append("_")
                .append(request.getRevision()).append("_")
                .append(request.getVersionNumber()).append("TEST")
                .append("</DocumentNumber>\n");
        sb.append("  <Title>").append(request.getTitle()).append("</Title>\n");
        sb.append("  <DocumentTypeId>").append(request.getDocumentTypeId()).append("</DocumentTypeId>\n");
        sb.append("  <Revision>").append(request.getRevision()).append("</Revision>\n");
        sb.append("  <HasFile>true</HasFile>\n");
        sb.append("  <AutoNumber>false</AutoNumber>\n");
        if (request.getAdherencia() != null) sb.append("  <AdherenciaMetodologica_multiSelect>").append(request.getAdherencia()).append("</AdherenciaMetodologica_multiSelect>\n");
        if (request.getLocalizador_singleSelect() != null) sb.append("  <Localizador_singleSelect>").append(request.getLocalizador_singleSelect()).append("</Localizador_singleSelect>\n");
        if (request.getAreaEmisora() != null) sb.append("  <AreaEmisora_singleSelect>").append(request.getAreaEmisora()).append("</AreaEmisora_singleSelect>\n");
        if (request.getComments() != null) sb.append("  <Comments>").append(request.getComments()).append("</Comments>\n");
        if (request.getAuthor() != null) sb.append("  <Author>").append(request.getAuthor()).append("</Author>\n");
        if (request.getDocumentStatusId() != null) sb.append("  <DocumentStatusId>").append(request.getDocumentStatusId()).append("</DocumentStatusId>\n");
        if (request.getFase() != null) sb.append("  <Fase_singleSelect>").append(request.getFase()).append("</Fase_singleSelect>\n");
        if (request.getEmisor() != null) sb.append("  <Emisororigen_singleSelect>").append(request.getEmisor()).append("</Emisororigen_singleSelect>\n");
        if (request.getRendicion() != null) sb.append("  <Rendicin_singleSelect>").append(request.getRendicion()).append("</Rendicin_singleSelect>\n");
        if (request.getGerenciaApi() != null) sb.append("  <Proyectoapi_singleSelect>").append(request.getGerenciaApi()).append("</Proyectoapi_singleSelect>\n");
        if (request.getTipoDocumento() != null) sb.append("  <TipoDeDocumento_singleSelect>").append(request.getTipoDocumento()).append("</TipoDeDocumento_singleSelect>\n");
        if (request.getEspecialidad() != null) sb.append("  <Especialidad_singleSelect>").append(request.getEspecialidad()).append("</Especialidad_singleSelect>\n");


        sb.append("</Document>\n");
        return sb.toString();
    }

    private String buildFileHeaderPart(String filename) {
        return "\n--" + BOUNDARY + "\n\n" +
                "X-Filename: " + filename + "\n\n";
    }

    @NoArgsConstructor
    @Data
    public static class JobStatusResponse {
        private String jobId;
        private String status;
        private String entityId;
        private String errorDetails;

        public boolean isDone() { return "DONE".equalsIgnoreCase(status); }
        public boolean isFailed() { return "FAILED".equalsIgnoreCase(status); }
        public boolean isInProgress() { return "IN_PROGRESS".equalsIgnoreCase(status); }
    }
}