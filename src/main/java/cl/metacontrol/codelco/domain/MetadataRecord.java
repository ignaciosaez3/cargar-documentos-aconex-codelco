package cl.metacontrol.codelco.domain;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MetadataRecord {

    private Long id;

    private String archivo;
    private String noDocumento;
    private String revision;
    private Integer version;
    private String titulo;
    private String estatus;
    private String estatusRevision;
    private String paquetes;
    private String hipervinculo;
    private String adherenciaMetodologica;
    private String areaEmisora;
    private String bloquear;
    private Integer cantidadAnotaciones;
    private String confidencial;
    private String creadoPor;
    private String codigoDivision;
    private String codigoNombreAlternativo;
    private String elementosRelacionados;
    private String emisorOrigen;
    private String especialidad;
    private String fase;
    private String fechaModificacion;
    private String fechaDelHito;
    private String fechaPrevistaEnvio;
    private String gerenciaApi;
    private String nombreArchivo;
    private String notasAdicionales;
    private String nroContrato;
    private String origenRevision;
    private String proveedor;
    private String rendicion;
    private String tamano;
    private String tipo;
    private String tipoDocumento;
    private String transmitido;
    private String transmitidoEn;
    private String vigente;
    private String wbs;
    private String ultimaFechaModificacionAnotacion;
    private String cod_loc_type;
    private Boolean enviado;
    private Long procesado;
    private Long peso;
    private String pathArchivo;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaTermino;
    private Boolean existeDoc;
    private Long proyectNo;
}
