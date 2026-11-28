package br.com.sauf_api.email;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BrevoEnvioEmailTest {

    private static final Email EMAIL = new Email("ana@exemplo.com", "Seu código", "texto 123456", "<p>123456</p>");

    @Test
    void enviaPelaApiComRemetenteNomeEChave() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BrevoEnvioEmail.URL_PADRAO);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        BrevoEnvioEmail envio = new BrevoEnvioEmail("SAUF <nao-responda@sauf.com.br>", "chave-teste", builder);

        servidor.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "chave-teste"))
                .andExpect(content().json("""
                        {"sender":{"email":"nao-responda@sauf.com.br","name":"SAUF"},
                         "to":[{"email":"ana@exemplo.com"}],
                         "subject":"Seu código",
                         "textContent":"texto 123456",
                         "htmlContent":"<p>123456</p>"}
                        """))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"messageId\":\"<1@brevo>\"}"));

        envio.enviar(EMAIL);

        servidor.verify();
    }

    @Test
    void falhaDaApiNaoLancaExcecao() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BrevoEnvioEmail.URL_PADRAO);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        BrevoEnvioEmail envio = new BrevoEnvioEmail("nao-responda@sauf.com.br", "chave-teste", builder);
        servidor.expect(requestTo("https://api.brevo.com/v3/smtp/email")).andRespond(withServerError());

        assertThatCode(() -> envio.enviar(EMAIL)).doesNotThrowAnyException();
        servidor.verify();
    }

    @Test
    void semChaveNaoSobe() {
        assertThatThrownBy(() -> new BrevoEnvioEmail("nao-responda@sauf.com.br", " ", RestClient.builder()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SAUF_BREVO_API_KEY");
    }
}
