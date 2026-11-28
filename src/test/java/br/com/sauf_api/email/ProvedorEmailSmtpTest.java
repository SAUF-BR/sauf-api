package br.com.sauf_api.email;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Sem SAUF_MAIL_PROVEDOR, o envio continua por SMTP (D-110). */
@SpringBootTest
@ActiveProfiles("test")
class ProvedorEmailSmtpTest {

    @Autowired EnvioEmail envio;

    @Test
    void usaSmtpPorPadrao() {
        assertThat(envio).isInstanceOf(SmtpEnvioEmail.class);
    }
}
