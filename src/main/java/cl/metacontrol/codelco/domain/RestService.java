package cl.metacontrol.codelco.domain;

import reactor.core.publisher.Mono;

public interface RestService {
    FileUploaded sendFile(String fileName, String base64Content);
    Mono<String> uploadLargeFile(String fileName, byte[] resource);
}
