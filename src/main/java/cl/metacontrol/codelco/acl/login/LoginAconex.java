package cl.metacontrol.codelco.acl.login;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import javax.net.ssl.SSLException;

@Service
public class LoginAconex {
    private final WebClient webClient;
    private final String grantType;
    private final String userId;
    private final String userSite;

    @Autowired
    public LoginAconex(@Value("${erp.baseUrl}") String baseUrl,
                       @Value("${erp.clientId}") String aconexUser,
                       @Value("${erp.clientSecret}") String aconexPass,
                       @Value("${erp.grant-type}") String grantType,
                       @Value("${erp.user_id}") String userId,
                       @Value("${erp.user_site}") String userSite
    ) throws SSLException {

        // 1. Configuramos SSL para ignorar la validacion de certificados (Insecure Mode)
        SslContext sslContext = SslContextBuilder
                .forClient()
                .trustManager(InsecureTrustManagerFactory.INSTANCE)
                .build();

        // 2. Creamos un HttpClient de Netty que use ese contexto SSL
        HttpClient httpClient = HttpClient.create()
                .secure(sslSpec -> sslSpec.sslContext(sslContext));

        // 3. Construimos el WebClient usando el conector de Reactor Netty
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeaders(headers -> headers.setBasicAuth(aconexUser, aconexPass))
                .build();

        this.grantType = grantType;
        this.userId = userId;
        this.userSite = userSite;
    }

    public Mono<String> obtenerTokenAconex() {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", grantType);
        formData.add("user_id", userId);
        formData.add("user_site", userSite);

        return webClient.post()
                .uri("/auth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue(formData)
                .retrieve()
                .bodyToMono(AconexTokenResponse.class)
                .map(AconexTokenResponse::getAccess_token)
                .onErrorMap(e -> new RuntimeException("Error al obtener el token: " + e.getMessage(), e));
    }

    @Data
    @NoArgsConstructor
    public static class AconexTokenResponse {
        String access_token;
        int expires_in;
    }
}