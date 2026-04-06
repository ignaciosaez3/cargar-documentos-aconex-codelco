package cl.metacontrol.codelco.acl.aconex;

import cl.metacontrol.codelco.acl.login.LoginAconex;
import cl.metacontrol.codelco.domain.RegisterDocumentRequest;
import cl.metacontrol.codelco.dto.aconex.AconexJobResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Component
public class AconexLargeFileClient {

    private final WebClient.Builder webClientBuilder;
    private final XmlMapper xmlMapper;

    @Value("${aconex.base-url}")
    private String baseUrl;

    @Value("${aconex.project-id}")
    private String projectId;

    public AconexLargeFileClient(WebClient.Builder webClientBuilder, LoginAconex loginAconex) {
        this.webClientBuilder = webClientBuilder
                .filter((request, next) -> loginAconex.obtenerTokenAconex()
                        .map(token -> ClientRequest.from(request)
                                .headers(headers -> headers.setBearerAuth(token))
                                .build())
                        .flatMap(next::exchange));
        this.xmlMapper = new XmlMapper();
    }

    private WebClient getWebClient() {
        return webClientBuilder
                .baseUrl(baseUrl)
                .build();
    }

    public Mono<String> uploadLargeFile(RegisterDocumentRequest docRequest, byte[] fileResource) {
        String xmlMetadata;
        try {
            xmlMetadata = xmlMapper.writeValueAsString(docRequest);
        } catch (JsonProcessingException e) {
            return Mono.error(new RuntimeException("Error serializing Aconex metadata", e));
        }

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("metadata", xmlMetadata, MediaType.APPLICATION_XML);
        builder.part("file", fileResource, MediaType.APPLICATION_OCTET_STREAM)
               .filename(docRequest.getFileName());

        MultiValueMap<String, HttpEntity<?>> multipartBody = builder.build();

        return getWebClient().post()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/projects/{projectId}/register")
                        .queryParam("asyncLargeFileRegister", "true")
                        .build(projectId))
                .contentType(MediaType.MULTIPART_MIXED) // Aconex expects multipart/mixed for this
                .header("Transfer-Encoding", "chunked")
                .body(BodyInserters.fromMultipartData(multipartBody))
                .retrieve()
                .bodyToMono(AconexJobResponse.class)
                .flatMap(this::pollJobStatus);
    }

    private Mono<String> pollJobStatus(AconexJobResponse initialResponse) {
        String jobId = initialResponse.getJobId();
        log.info("Iniciando polling para JobId: {}", jobId);
        
        return getWebClient().get()
                .uri("/api/projects/{projectId}/backgroundJob/status/{jobId}", projectId, jobId)
                .retrieve()
                .bodyToMono(AconexJobResponse.class)
                .expand(response -> {
                    if ("IN_PROGRESS".equals(response.getStatus())) {
                        return Mono.delay(Duration.ofSeconds(5))
                                .flatMap(d -> getWebClient().get()
                                        .uri("/api/projects/{projectId}/backgroundJob/status/{jobId}", projectId, jobId)
                                        .retrieve()
                                        .bodyToMono(AconexJobResponse.class));
                    }
                    return Mono.empty();
                })
                .last()
                .flatMap(finalResponse -> {
                    if ("DONE".equals(finalResponse.getStatus())) {
                        log.info("Carga completada con éxito. DocumentId: {}", finalResponse.getRegisteredDocumentId());
                        return Mono.just(finalResponse.getRegisteredDocumentId());
                    } else {
                        log.error("Carga fallida. Estado: {}", finalResponse.getStatus());
                        return Mono.error(new RuntimeException("Aconex upload failed with status: " + finalResponse.getStatus()));
                    }
                });
    }
}
