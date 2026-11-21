package ao.co.nzoji.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest 
class EmailServiceIntegrationTest {

    @Autowired
    private EmailService emailService;

    @Test
    void shouldSendTestEmail() {

        String recipient = System.getenv("NZOJI_TEST_EMAIL");

        if (recipient == null || recipient.isBlank()) {
            throw new IllegalStateException(
                "Define NZOJI_TEST_EMAIL antes de executar o teste."
            );
        }

        emailService.sendEmail(
            recipient,
            "Teste de e-mail - Nzoji",
            """
            Olá!

            Este é um e-mail de teste enviado pela plataforma Nzoji.

            A configuração do serviço de e-mail está a funcionar.

            Equipa Nzoji
            """
        );
    }
}
