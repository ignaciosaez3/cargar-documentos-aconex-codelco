package cl.metacontrol.codelco.domain;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class FileUploaded {
    private String fileName;
    private Long fileSize;
}
