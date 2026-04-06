package cl.metacontrol.codelco.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProcessErrorDTO {
    private Long id;
    private String fileName;
    private String error;
}
