package br.com.sauf_api.email;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Com SAUF_MAIL_PROVEDOR=brevo, a API sobe com o BrevoEnvioEmail no lugar do SMTP (D-110). */
@SpringBootTest(properties = {"sauf.mail.provedor=brevo", "sauf.mail.brevo.api-key=chave-teste"})
@ActiveProfiles("test")
class ProvedorEmailBrevoTest {

    @Autowired EnvioEmail envio;

    @Test
    void usaBrevo() {
        assertThat(envio).isInstanceOf(BrevoEnvioEmail.class);
    }
}
