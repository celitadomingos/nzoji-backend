package ao.co.nzoji.security;

import java.io.IOException;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class PasswordChangeRequiredFilter
        extends OncePerRequestFilter {

    private final UserRepository userRepository;

    public PasswordChangeRequiredFilter(
            UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            filterChain.doFilter(request, response);
            return;
        }

        String email = jwtAuth.getToken()
                .getSubject()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null) {
            response.sendError(
                HttpStatus.UNAUTHORIZED.value(),
                "Utilizador não encontrado."
            );
            return;
        }

        // Conta bloqueada ou desactivada
        if (!"ACTIVE".equals(user.getAccountStatus().name())) {
            response.sendError(
                HttpStatus.FORBIDDEN.value(),
                "Esta conta não está activa."
            );
            return;
        }

        // Se a senha já foi alterada, permitir acesso normal
        if (!user.isMustChangePassword()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getServletPath();
        String method = request.getMethod();

        // Permitir apenas a alteração da palavra-passe
        if (
            "POST".equals(method) &&
            "/api/auth/change-password".equals(path)
        ) {
            filterChain.doFilter(request, response);
            return;
        }

        response.sendError(
            HttpStatus.FORBIDDEN.value(),
            "Deves alterar a palavra-passe antes de continuar."
        );
    }
}