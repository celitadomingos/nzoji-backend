
package ao.co.nzoji.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ao.co.nzoji.dto.request.ChangePasswordRequest;
import ao.co.nzoji.dto.request.ForgotPasswordRequest;
import ao.co.nzoji.dto.request.ResetPasswordRequest;
import ao.co.nzoji.model.PasswordResetToken;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.PasswordResetTokenRepository;
import ao.co.nzoji.repository.UserRepository;

@Service
public class PasswordService {

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;

    @Value("${nzoji.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    public PasswordService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetTokenRepository tokenRepository,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
    }

    // ALTERAÇÃO DE PALAVRA-PASSE

    @Transactional
    public void changePassword(
            String email,
            ChangePasswordRequest request) {

        String normalizedEmail = email.trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilizador não encontrado."
                ));

        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A palavra-passe actual está incorrecta."
            );
        }

        validateNewPassword(
                request.newPassword(),
                request.confirmPassword(),
                user
        );

        user.setPassword(
                passwordEncoder.encode(request.newPassword())
        );

        user.setMustChangePassword(false);

        userRepository.save(user);

        tokenRepository.invalidateUnusedTokens(
                user.getId(),
                Instant.now()
        );
    }

    // PEDIDO DE RECUPERAÇÃO

    public void forgotPassword(ForgotPasswordRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Não revelar se o e-mail existe
        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null) {
            return;
        }

        // Gerar token aleatório
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        PasswordResetToken resetToken =
                new PasswordResetToken();

        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setUser(user);
        resetToken.setExpiresAt(
                Instant.now().plus(30, ChronoUnit.MINUTES)
        );

        // Guardar antes do envio do e-mail
        tokenRepository.saveAndFlush(resetToken);

        String resetLink = frontendUrl
                + "/reset-password?token="
                + rawToken;

        String emailBody = """
                Olá, %s!

                Recebemos um pedido de recuperação da
                palavra-passe da tua conta no Nzoji.

                Para definires uma nova palavra-passe,
                utiliza o seguinte link:

                %s

                Este link expira em 30 minutos e só pode
                ser utilizado uma vez.

                Se não solicitaste esta alteração,
                ignora esta mensagem.

                Equipa Nzoji
                """.formatted(user.getName(), resetLink);

        emailService.sendEmail(
                user.getEmail(),
                "Nzoji - Recuperação de palavra-passe",
                emailBody
        );
    }

    // REDEFINIÇÃO DE PALAVRA-PASSE

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        String tokenHash = hashToken(request.token());

        PasswordResetToken resetToken =
                tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "O link de recuperação é inválido ou expirou."
                ));

        Instant now = Instant.now();

        if (resetToken.getUsedAt() != null ||
                !resetToken.getExpiresAt().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O link de recuperação é inválido ou expirou."
            );
        }

        User user = resetToken.getUser();

        validateNewPassword(
                request.newPassword(),
                request.confirmPassword(),
                user
        );

        user.setPassword(
                passwordEncoder.encode(request.newPassword())
        );

        // A recuperação normal não deve, por si só,
        // concluir um primeiro acesso obrigatório.
        userRepository.save(user);

        // Invalidar todos os links ainda disponíveis
        tokenRepository.invalidateUnusedTokens(
                user.getId(),
                now
        );
    }

    // VALIDAÇÕES COMUNS

    private void validateNewPassword(
            String newPassword,
            String confirmPassword,
            User user) {

        if (newPassword == null ||
                newPassword.length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A nova palavra-passe deve ter pelo menos 8 caracteres."
            );
        }

        if (!newPassword.equals(confirmPassword)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "As novas palavras-passe não coincidem."
            );
        }

        if (passwordEncoder.matches(
                newPassword,
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A nova palavra-passe deve ser diferente da actual."
            );
        }
    }

    // HASH DO TOKEN

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "Não foi possível processar o token.",
                    e
            );
        }
    }
}
