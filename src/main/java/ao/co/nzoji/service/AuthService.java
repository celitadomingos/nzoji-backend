
package ao.co.nzoji.service;

import java.util.Locale;


import ao.co.nzoji.dto.request.LoginRequest;
import ao.co.nzoji.dto.response.LoginResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ao.co.nzoji.dto.request.RegisterCompanyRequest;
import ao.co.nzoji.dto.request.RegisterStudentRequest;
import ao.co.nzoji.dto.response.RegisterResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;

        
    }

    // Registo de estudante
    @Transactional
    public RegisterResponse registerStudent(
            RegisterStudentRequest request) {

        return registerUser(
            request.name(),
            request.email(),
            request.password(),
            request.confirmPassword(),
            Role.STUDENT
        );
    }

    // Registo de empresa
    @Transactional
    public RegisterResponse registerCompany(
            RegisterCompanyRequest request) {

        return registerUser(
            request.name(),
            request.email(),
            request.password(),
            request.confirmPassword(),
            Role.COMPANY
        );
    }

    // Registo comum
    private RegisterResponse registerUser(
            String name,
            String email,
            String password,
            String confirmPassword,
            Role role) {

        String normalizedEmail =
            email.trim().toLowerCase(Locale.ROOT);

        // Validar palavras-passe
        if (!password.equals(confirmPassword)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "As palavras-passe não coincidem."
            );
        }

        // Validar e-mail institucional para estudantes
        if (
            role == Role.STUDENT &&
            !normalizedEmail.matches(
                "^[^\\s@]+@isptec\\.co\\.ao$"
            )
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Utiliza o teu e-mail institucional (@isptec.co.ao)."
            );
        }

        // Verificar se o e-mail já está registado
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Este endereço de e-mail já está registado no Nzoji."
            );
        }

        // Criar utilizador
        User user = new User();

        user.setName(name.trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);

        // Guardar na base de dados
        User savedUser = userRepository.save(user);

        // Devolver resposta
        return new RegisterResponse(
            "Conta criada com sucesso.",
            savedUser.getId(),
            savedUser.getName(),
            savedUser.getEmail(),
            savedUser.getRole().name(),
            savedUser.isEmailVerified()
        );
    }


    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String email = request.email()
            .trim()
            .toLowerCase(java.util.Locale.ROOT);

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou palavra-passe incorrectos."
            ));

        if (!passwordEncoder.matches(
                request.password(),
                user.getPassword())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou palavra-passe incorrectos."
            );
        }

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Esta conta não está activa."
            );
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
            token,
            "Bearer",
            3600,
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole().name(),
            user.isMustChangePassword()
        );
    }

}
