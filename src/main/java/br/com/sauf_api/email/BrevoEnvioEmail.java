package br.com.sauf_api.email;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Envio pela API HTTP do Brevo (D-110), para hospedagens que bloqueiam SMTP (Railway Trial e
 * Hobby, Render grátis). Ativado com SAUF_MAIL_PROVEDOR=brevo e SAUF_BREVO_API_KEY. O
 * remetente (SAUF_MAIL_FROM) precisa estar verificado no Brevo (Senders, domains & IPs).
 * Como no SMTP, falha de envio não lança exceção: fica no log e a pessoa pode pedir de novo.
 */
@Component
@ConditionalOnProperty(prefix = "sauf.mail", name = "provedor", havingValue = "brevo")
public class BrevoEnvioEmail implements EnvioEmail {

    static final String URL_PADRAO = "https://api.brevo.com/v3";

    private static final Logger log = LoggerFactory.getLogger(BrevoEnvioEmail.class);

    private final RestClient cliente;
    private final InternetAddress remetente;

    @Autowired
    public BrevoEnvioEmail(
            @Value("${sauf.mail.remetente}") String remetente,
            @Value("${sauf.mail.brevo.api-key:}") String apiKey) {
        this(remetente, apiKey, RestClient.builder()
                .baseUrl(URL_PADRAO)
                .requestFactory(fabricaComTimeout()));
    }

    BrevoEnvioEmail(String remetente, String apiKey, RestClient.Builder builder) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "SAUF_MAIL_PROVEDOR=brevo exige SAUF_BREVO_API_KEY (Brevo > SMTP & API > API keys).");
        }
        this.remetente = lerRemetente(remetente);
        this.cliente = builder
                .defaultHeader("api-key", apiKey)
                .defaultHeader("accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public void enviar(Email email) {
        Map<String, Object> remetenteJson = new LinkedHashMap<>();
        remetenteJson.put("email", remetente.getAddress());
        if (remetente.getPersonal() != null) {
            remetenteJson.put("name", remetente.getPersonal());
        }

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("sender", remetenteJson);
        corpo.put("to", List.of(Map.of("email", email.para())));
        corpo.put("subject", email.assunto());
        corpo.put("textContent", email.texto());
        corpo.put("htmlContent", email.html());

        try {
            cliente.post()
                    .uri("/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corpo)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("Não foi possível enviar o e-mail \"{}\" para {} pelo Brevo",
                    email.assunto(), email.para(), e);
        }
    }

    /** Aceita "Nome <email@dominio>" ou só "email@dominio", como no SMTP. */
    private static InternetAddress lerRemetente(String remetente) {
        try {
            return new InternetAddress(remetente, true);
        } catch (AddressException e) {
            throw new IllegalStateException("SAUF_MAIL_FROM inválido: " + remetente, e);
        }
    }

    private static JdkClientHttpRequestFactory fabricaComTimeout() {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory();
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        return fabrica;
    }
}
