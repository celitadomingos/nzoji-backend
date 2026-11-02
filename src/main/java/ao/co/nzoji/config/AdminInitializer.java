
package ao.co.nzoji.config;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;
import ao.co.nzoji.service.EmailService;

@Component
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${nzoji.bootstrap.admin.enabled:false}")
    private boolean enabled;

    @Value("${nzoji.bootstrap.admin.name:}")
    private String adminName;

    @Value("${nzoji.bootstrap.admin.email:}")
    private String adminEmail;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (!enabled || userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        if (adminName.isBlank() || adminEmail.isBlank()) {
            throw new IllegalStateException(
                "Configura o nome e e-mail do administrador."
            );
        }

        String email = adminEmail.trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException(
                "Já existe uma conta com este e-mail."
            );
        }

        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);

        String temporaryPassword = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        User admin = new User();
        admin.setName(adminName.trim());
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(temporaryPassword));
        admin.setRole(Role.ADMIN);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(false);
        admin.setMustChangePassword(true);

        userRepository.saveAndFlush(admin);

        emailService.sendEmail(
            email,
            "Nzoji - Conta de administrador",
            """
            Olá, %s!

            A tua conta de administrador do Nzoji foi criada.

            E-mail: %s

            Palavra-passe temporária:
            %s

            Deverás alterar a palavra-passe no primeiro acesso.

            Equipa Nzoji
            """.formatted(
                adminName.trim(),
                email,
                temporaryPassword
            )
        );
    }
}
