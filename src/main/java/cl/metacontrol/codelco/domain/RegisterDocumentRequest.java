package cl.metacontrol.codelco.domain;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JacksonXmlRootElement(localName = "Document")
public class RegisterDocumentRequest {
    @JacksonXmlProperty(localName = "FileName")
    private String FileName;
    @JacksonXmlProperty(localName = "HasFile")
    private Boolean HasFile;
    @JacksonXmlProperty(localName = "Title")
    private String Title;
    @JacksonXmlProperty(localName = "Localizador_singleSelect")
    private String Localizador_singleSelect;
    @JacksonXmlProperty(localName = "Rendicin_singleSelect")
    private String Rendicion;
    @JacksonXmlProperty(localName = "DocumentTypeID")
    private Long DocumentTypeId;
    @JacksonXmlProperty(localName = "Revision")
    private String Revision;
    @JacksonXmlProperty(localName = "Especialidad_singleSelect")
    private String Especialidad;
    @JacksonXmlProperty(localName = "DocumentNumber")
    private String DocumentNumber;
    @JacksonXmlProperty(localName = "MilestoneDate")
    private String MilestoneDate;
    @JacksonXmlProperty(localName = "AreaEmisora_singleSelect")
    private String AreaEmisora;
    @JacksonXmlProperty(localName = "Comments")
    private String Comments;
    @JacksonXmlProperty(localName = "Proyectoapi_singleSelect")
    private String GerenciaApi;
    @JacksonXmlProperty(localName = "TipoDeDocumento_singleSelect")
    private String TipoDocumento;
    @JacksonXmlProperty(localName = "AccessList")
    private Integer AccessList;
    @JacksonXmlProperty(localName = "PlannedSubmissionDate")
    private String PlannedSubmissionDate;
    @JacksonXmlProperty(localName = "Emisororigen_singleSelect")
    private String Emisor;
    @JacksonXmlProperty(localName = "AdherenciaMetodologica_singleSelect")
    private String Adherencia;
    @JacksonXmlProperty(localName = "Fase_singleSelect")
    private String Fase;
    @JacksonXmlProperty(localName = "Author")
    private String Author;
    @JacksonXmlProperty(localName = "DocumentStatusId")
    private Long DocumentStatusId;
    @JacksonXmlProperty(localName = "VersionNumber")
    private Integer VersionNumber;
    @JacksonXmlProperty(localName = "EstatusRevision")
    private String EstatusRevision;
    @JacksonXmlProperty(localName = "ProyectNo")
    private Long ProyectNo;
}
