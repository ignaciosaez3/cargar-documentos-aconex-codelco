package cl.metacontrol.codelco.domain;


import cl.metacontrol.codelco.acl.loadFile.AconexLargeFileRegisterService;
import cl.metacontrol.codelco.acl.login.LoginAconex;
import cl.metacontrol.codelco.domain.externalfilesystem.SftpService;
import cl.metacontrol.codelco.repository.MetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessDataCommand {

    private final MetadataRepository metadataRepository;
    private final SftpService sftpService;
    private final RestService restService;
    private final LoginAconex loginAconex;

    private final AconexLargeFileRegisterService aconex;

    @Value("${aconex.project-id}")
    private String projectId;

    @Value("${erp.user_site}")
    private String hostName;


    public boolean execute(MetadataRecord data) {
        log.info("Procesando registro: {}", data.getNombreArchivo());

        try {

            Optional<Long> sizeFile = sftpService.getFileSize(data.getArchivo());

            if (sizeFile.isPresent()) {
                InputStream fileStream = sftpService.getFileStream(data.getArchivo());
                handleFileExists(data, sizeFile.get(), fileStream);
            } else {
                handleFileNotFound(data);
            }
            return true;
        } catch (Exception e) {
            log.error("Error inesperado procesando registro {}", data.getId(), e);
            data.setProcesado(1L);
            metadataRepository.updateMetadata(data);
            return false;
        }
    }
    private String mapEstatusRevision(String valorSgdoc) {
        if (valorSgdoc == null) return null;

        return switch (valorSgdoc.trim()) {
            case "Sin observaciones / APROBADO" -> "Sin observaciones";
            case "APROBADO CON OBSERVACIONES" -> "Con observaciones";
            case "RECHAZADO" -> "El documento requiere mayor desarrollo";

            default -> valorSgdoc; // O podrías lanzar una excepcion o retornar un valor por defecto
        };
    }

    private RegisterDocumentRequest mapToRequest(MetadataRecord data) {

        validateMandatory(data);

        return RegisterDocumentRequest.builder()
                .FileName(data.getNombreArchivo())
                .Title(data.getTitulo())
                .Revision(data.getRevision())
                .DocumentNumber(data.getNoDocumento())
                .Author(data.getCreadoPor())
                .Localizador_singleSelect(data.getWbs())
                .Emisor(data.getEmisorOrigen())
                .DocumentTypeId(mapDocumentType(data.getTipo()))
                .DocumentStatusId(mapStatus(data.getEstatus()))
                .HasFile(Boolean.TRUE.equals(data.getExisteDoc()))
                .PlannedSubmissionDate(data.getFechaPrevistaEnvio())
                .Fase(data.getFase())
                .Especialidad(data.getEspecialidad())
                .TipoDocumento(data.getTipoDocumento())
                .GerenciaApi(data.getGerenciaApi())
                .AreaEmisora(data.getAreaEmisora())
                .Rendicion(data.getRendicion())
                .Adherencia(data.getAdherenciaMetodologica())
                .VersionNumber(data.getVersion())
                .MilestoneDate(data.getFechaDelHito())
                .EstatusRevision(mapEstatusRevision(data.getEstatusRevision()))
                .Comments(data.getNotasAdicionales())
                .ProyectNo(data.getProyectNo())
                .VersionNumber(data.getVersion())
                .build();
    }

    private Integer mapConfidential(Boolean confidential) {
        return Boolean.TRUE.equals(confidential) ? 1 : 0;
    }

    private void validateMandatory(MetadataRecord data) {
        // Validacion de campos tipo String (usando isBlank para detectar vacios o espacios)
        if (isBlank(data.getTitulo()))
            throw new IllegalArgumentException("Titulo es obligatorio");

        if (isBlank(data.getNoDocumento()))
            throw new IllegalArgumentException("No. de documento es obligatorio");

        if (isBlank(data.getRevision()))
            throw new IllegalArgumentException("Revision es obligatorio");

        if (isBlank(data.getTipo()))
            throw new IllegalArgumentException("Tipo es obligatorio");

        if (isBlank(data.getEstatus()))
            throw new IllegalArgumentException("Estatus es obligatorio");

        if (isBlank(data.getCreadoPor()))
            throw new IllegalArgumentException("Creado por es obligatorio");

        if (isBlank(data.getArchivo()))
            throw new IllegalArgumentException("Path de Archivo es obligatorio");

        if (isBlank(data.getNombreArchivo()))
            throw new IllegalArgumentException("Nombre del Archivo es obligatorio");

        if (isBlank(data.getAreaEmisora()))
            throw new IllegalArgumentException("Area Emisora es obligatorio");

        if (isBlank(data.getEmisorOrigen()))
            throw new IllegalArgumentException("Emisor/Origen es obligatorio");

        if (isBlank(data.getFase()))
            throw new IllegalArgumentException("Fase es obligatorio");

        if (isBlank(data.getGerenciaApi()))
            throw new IllegalArgumentException("Gerencia/API es obligatorio");

        if (isBlank(data.getTipoDocumento()))
            throw new IllegalArgumentException("Tipo de Documento es obligatorio");

        if (isBlank(data.getEspecialidad()))
            throw new IllegalArgumentException("Especialidad es obligatorio");

        if (isBlank(data.getWbs()))
            throw new IllegalArgumentException("WBS es obligatorio");

        if (isBlank(data.getRendicion()))
            throw new IllegalArgumentException("Rendicion es obligatorio");


        if (isBlank(data.getNroContrato()))
            throw new IllegalArgumentException("Nro. de Contrato es obligatorio");

        if (isBlank(data.getProveedor()))
            throw new IllegalArgumentException("Proveedor es obligatorio");

        if (isBlank(data.getCodigoNombreAlternativo()))
            throw new IllegalArgumentException("Codigo/Nombre Alternativo es obligatorio");

    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private Long mapDocumentType(String tipo) {

        if (tipo == null) return null;

        return switch (tipo.trim().toLowerCase()) {
            case "correspondencia" -> 1207959818L;
            case "documento contratos" -> 1207960690L;
            case "documento de gestión" -> 1207961120L;
            case "documento externo" -> 1207961277L;
            case "documento interno" -> 1207961286L;
            case "documento vendor" -> 1207960590L;
            case "nota interna" -> 1207963003L;
            case "plano" -> 1207959557L;

            default -> throw new IllegalArgumentException(
                    "Tipo de documento no mapeado: " + tipo);
        };
    }

    private Long mapStatus(String status) {

        if (status == null) return null;

        return switch (status.trim().toLowerCase()) {
            case "certificado" -> 1207959685L;
            case "emitido as-built" -> 1207959871L;
            case "emitido para anulación" -> 1353331688024834262L;
            case "emitido para aprobación" -> 1207959606L;
            case "emitido para compra" -> 1207959613L;
            case "emitido para construcción" -> 1207959607L;
            case "emitido para coordinacion" -> 1207959922L;
            case "emitido para cotización" -> 1207959615L;
            case "emitido para información" -> 1207959612L;
            case "emitido para licitación" -> 1207959901L;
            case "emitido para respuesta" -> 1353331688024834691L;
            case "emitido para revisión" -> 1207959768L;
            case "emitido para siguiente fase" -> 1353331688024834937L;
            case "emitido para uso" -> 1207959617L;
            case "redline" -> 1207959781L;
            case "reservado" -> 1207959928L;
            case "respondido" -> 1207959809L;

            default -> throw new IllegalArgumentException(
                    "Estatus no mapeado: " + status);
        };
    }





    private void handleFileExists(MetadataRecord data, Long sizeFile, InputStream fileStream) throws Exception {
        log.info("Archivo {} encontrado en SFTP, enviando por REST...", data.getNombreArchivo());
        try {
            data.setExisteDoc(true);
            data.setFechaInicio(LocalDateTime.now());

            String token = loginAconex.obtenerTokenAconex().block();
            var request = mapToRequest(data);

            AconexLargeFileRegisterService.JobStatusResponse response = aconex.registerLargeFile(token, request, fileStream, data.getNombreArchivo());

            if ("DONE".equalsIgnoreCase(response.getStatus())){
//                var respuesta = sftpService.deleteFileIfExists(data.getArchivo());
                data.setEnviado(true);

            }else {
                metadataRepository.saveFromMetadata(data);
            }

            data.setFechaTermino(LocalDateTime.now());
            data.setProcesado(1L);

            data.setPeso(sizeFile);

            metadataRepository.updateMetadata(data);
            log.info("Registro {} procesado exitosamente.", data.getId());
        } catch (Exception e) {
            log.error("Error al enviar archivo por REST para registro {}", data.getId(), e);
            data.setProcesado(1L);
            if (data.getFechaTermino() == null) {
                data.setFechaTermino(LocalDateTime.now());
            }
            metadataRepository.updateMetadata(data);
            throw e;
        }
    }


    private void handleFileNotFound(MetadataRecord data) {
        log.warn("Archivo {} no encontrado en SFTP. Registrando en tabla de faltantes.", data.getNombreArchivo());

        MissingRecord missingRecord = MissingRecord.builder()
                .externalDataId(data.getId())
                .fileName(data.getNombreArchivo())
                .reason("FILE_NOT_FOUND_SFTP")
                .build();

//        missingRecordRepository.save(missingRecord);

        data.setExisteDoc(false);
        data.setEnviado(false);
        data.setProcesado(1L);
        metadataRepository.saveFromMetadata(data);
        metadataRepository.updateMetadata(data);
    }
}
