package cl.metacontrol.codelco.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ProcessingReportDTO {
    private int totalProcessed;
    private int successful;
    private int failed;
    private List<ProcessErrorDTO> errors;
}
