package cl.metacontrol.codelco.repository;

import cl.metacontrol.codelco.domain.DataAudit;
import cl.metacontrol.codelco.domain.MetadataRecord;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

@Repository
public class MetadataRepository {

    private final JdbcTemplate primaryJdbcTemplate;
    private final JdbcTemplate secondaryJdbcTemplate;

    @Value("${queries.metadata.find-to-process}")
    private String sqlFindToProcess;

    // Inyeccion explicita del bean primaryJdbcTemplate y secondaryJdbcTemplate definido en DatabaseConfig
    public MetadataRepository(@Qualifier("primaryJdbcTemplate") JdbcTemplate jdbcTemplatePrimary,@Qualifier("secondaryJdbcTemplate") JdbcTemplate jdbcTemplateSecondary) {
        this.primaryJdbcTemplate = jdbcTemplatePrimary;
        this.secondaryJdbcTemplate = jdbcTemplateSecondary;
    }

    private final RowMapper<MetadataRecord> rowMapper = (rs, rowNum) -> MetadataRecord.builder()
            .id(rs.getLong("id"))
            .noDocumento(rs.getString("No. de documento"))
            .revision(rs.getString("Revisión"))
            .titulo(rs.getString("Título"))
            .tipo(rs.getString("Tipo"))
            .estatus(rs.getString("Estatus"))
            .archivo(rs.getString("PathdeArchivo"))
            .fechaDelHito(rs.getString("Fecha del hito"))
            .fechaPrevistaEnvio(rs.getString("Fecha prevista de envío"))
            .creadoPor(rs.getString("Creado por"))
            .notasAdicionales(rs.getString("Notas adicionales"))
            .adherenciaMetodologica(rs.getString("Adherencia Metodologica"))
            .areaEmisora(rs.getString("Area Emisora"))
            .codigoDivision(rs.getString("Código División"))
            .codigoNombreAlternativo(rs.getString("Código/Nombre Alternativo"))
            .emisorOrigen(rs.getString("Emisor/Origen"))
            .especialidad(rs.getString("Especialidad"))
            .estatusRevision(rs.getString("Estatus de Revisión"))
            .fase(rs.getString("Fase"))
            .gerenciaApi(rs.getString("Gerencia/API"))
            .nroContrato(rs.getString("Nro. de Contrato"))
            .proveedor(rs.getString("Proveedor"))
            .rendicion(rs.getString("Rendición"))
            .tipoDocumento(rs.getString("Tipo de Documento"))
            .wbs(rs.getString("WBS"))
            .nombreArchivo(rs.getString("Archivo"))
            .version(rs.getInt("version"))
            .proyectNo(rs.getLong("projectno"))
            .build();



    public List<MetadataRecord> findRecordsToProcess(int limit) {
        return primaryJdbcTemplate.query(sqlFindToProcess, rowMapper, limit);
    }


    public void saveFromMetadata(MetadataRecord doc) {
        String sql = "INSERT INTO DocumentosExterno (" +
                "no_documento, revision, titulo, tipo, estatus, archivo, " +
                "fecha_hito, fecha_prevista_envio, creado_por, notas_adicionales, " +
                "adherencia_metodologica, area_emisora, codigo_division, cod_nombre_alternativo, " +
                "emisor_origen, especialidad, fase, gerencia_api, rendicion, " +
                "tipo_documento, wbs, proveedor, enviado, procesado, nro_contrato" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            secondaryJdbcTemplate.update(sql,
                    doc.getNoDocumento(),
                    doc.getRevision(),
                    doc.getTitulo(),
                    doc.getTipo(),
                    doc.getEstatus(),
                    doc.getNombreArchivo(),

                    null,
                    null,
                    doc.getCreadoPor(),
                    doc.getNotasAdicionales(),
                    doc.getAdherenciaMetodologica(),
                    doc.getAreaEmisora(),
                    doc.getCodigoDivision(),
                    doc.getCodigoNombreAlternativo(),
                    doc.getEmisorOrigen(),
                    doc.getEspecialidad(),
                    doc.getFase(),
                    doc.getGerenciaApi(),
                    doc.getRendicion(),
                    doc.getTipoDocumento(),
                    doc.getWbs(),
                    doc.getProveedor(),

                    (doc.getEnviado() != null && doc.getEnviado()) ? 1 : 0,
                    doc.getProcesado() != null ? String.valueOf(doc.getProcesado()) : null,
                    doc.getNroContrato()
            );
        } catch (Exception e) {
            System.err.println("Error al insertar el documento: " + doc.getNoDocumento() + ". Motivo: " + e.getMessage());
        }
    }


    public void updateMetadata(MetadataRecord data) {
        String sql = "UPDATE externoaconex SET procesado = ?, peso = ?, fecha_inicio = ?, fecha_termino = ?, existe_doc = ?, enviado= ? WHERE id = ?";
        primaryJdbcTemplate.update(sql,
                data.getProcesado(),
                data.getPeso(),
                data.getFechaInicio() != null ? Timestamp.valueOf(data.getFechaInicio()) : null,
                data.getFechaTermino() != null ? Timestamp.valueOf(data.getFechaTermino()) : null,
                data.getExisteDoc(),
                data.getEnviado(),
                data.getId()
        );
    }
}
