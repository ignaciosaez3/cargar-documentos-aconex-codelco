package cl.metacontrol.codelco.dto.aconex;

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
@JacksonXmlRootElement(localName = "BackgroundJob")
public class AconexJobResponse {
    @JacksonXmlProperty(localName = "JobId")
    private String jobId;
    
    @JacksonXmlProperty(localName = "IsAsync")
    private Boolean isAsync;
    
    @JacksonXmlProperty(localName = "Status")
    private String status;
    
    @JacksonXmlProperty(localName = "RegisteredDocumentId")
    private String registeredDocumentId;
}
