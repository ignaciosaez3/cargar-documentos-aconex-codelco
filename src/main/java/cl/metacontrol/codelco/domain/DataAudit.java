package cl.metacontrol.codelco.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class DataAudit {
    private Long id;
    private String name;
    private String integracion;
    private LocalDateTime dateStar;
    private LocalDateTime dateEnd;
}
