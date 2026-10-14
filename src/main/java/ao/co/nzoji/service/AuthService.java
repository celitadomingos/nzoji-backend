package ao.co.nzoji.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import ao.co.nzoji.dto.request.RegisterCompanyRequest;
import ao.co.nzoji.dto.request.RegisterStudentRequest;
import ao.co.nzoji.dto.response.RegisterResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;

@Service 
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional 
    public RegisterResponse registerStudent(RegisterStudentRequest request) {
        return registerUser(
            request.name(),
            request.email(),
            request.password(),
            request.confirmPassword(),
            Role.STUDENT
        );
    }

    @Transactional 
    public RegisterResponse registerCompany(RegisterCompanyRequest request) {
        return registerUser(
            request.name(),
            request.email(),
            request.password(),
            request.confirmPassword(),
            Role.COMPANY
        );
    }

    private RegisterResponse registerUser(
        String name,
        String email,
        String password,
        String confirmPassword,
        Role role) {

        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                "As palavras-passe não coincidem"
            );
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                "Já existe uma conta com este e-mail"
            );
        }

        User user = new User();

        user.setName(name.trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);

        User savedUser = userRepository.save(user);

        return new RegisterResponse(
            "Conta criada com sucesso.",
            savedUser.getId(),
            savedUser.getName(),
            savedUser.getEmail(),
            savedUser.getRole().name(),
            savedUser.isEmailVerified()
        );
    }
}
