package cl.metacontrol.codelco.domain;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MissingRecord {
    private Long id;
    private Long externalDataId;
    private String fileName;
    private String reason;
}
