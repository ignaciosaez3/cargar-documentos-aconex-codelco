package cl.metacontrol.codelco.acl.externalapi;

import cl.metacontrol.codelco.acl.aconex.AconexLargeFileClient;
import cl.metacontrol.codelco.acl.login.LoginAconex;
import cl.metacontrol.codelco.domain.FileUploaded;
import cl.metacontrol.codelco.domain.RegisterDocumentRequest;
import cl.metacontrol.codelco.domain.RestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Random;

@Slf4j
@Service
public class RestServiceImpl implements RestService {

    private final LoginAconex loginAconex;
    private final WebClient webClient;
    private final AconexLargeFileClient aconexClient;

    public RestServiceImpl(LoginAconex loginAconex, WebClient.Builder webClientBuilder, AconexLargeFileClient aconexClient) {
        this.loginAconex = loginAconex;
        this.webClient = webClientBuilder
                .baseUrl("https://us1.aconex.com")
                .build();
        this.aconexClient = aconexClient;

    }

    @Override
    public FileUploaded sendFile(String fileName, String base64Content) {
        int randomFileSize = new Random().nextInt(1, 10);
        try {
            Thread.sleep(100 * randomFileSize);
            log.info("Simulando envío por REST de archivo: {}", fileName);

            // El usuario solicitó obtener el peso del archivo de la respuesta.
            // Simulamos una respuesta JSON que contenga el peso.
            return FileUploaded.builder()
                    .fileName(fileName)
                    .fileSize((long) (1024 * 1024 * randomFileSize)) // Simulamos un peso aleatorio entre 1 y 10 MB
                    .build();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public Mono<String> uploadLargeFile(String fileName, byte[] resource) {
        log.info("Iniciando carga de archivo pesado a Aconex: {}", fileName);

        // Aquí podrías derivar estos datos de la lógica de negocio o metadatos del archivo
        RegisterDocumentRequest docRequest = RegisterDocumentRequest.builder()
                .DocumentNumber("DOC-" + System.currentTimeMillis())
                .Revision("A")
                .HasFile(true)
                .FileName(fileName)
                .build();

        return aconexClient.uploadLargeFile(docRequest, resource);
    }
}
