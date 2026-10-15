package ao.co.nzoji.service;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ao.co.nzoji.dto.request.CreateInternalUserRequest;
import ao.co.nzoji.dto.response.UserResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;

@Service

public class AdminService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createAdmin(CreateInternalUserRequest request) {
        return createInternalUser(request, Role.ADMIN);
    }

    @Transactional
    public UserResponse createExtension(CreateInternalUserRequest request) {
        return createInternalUser(request, Role.EXTENSION);
    }

    private UserResponse createInternalUser(
            CreateInternalUserRequest request,
            Role role) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Já existe uma conta com este email."
            );
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);

        User savedUser = userRepository.save(user);

        return new UserResponse(
            savedUser.getId(),
            savedUser.getName(),
            savedUser.getEmail(),
            savedUser.getRole().name(),
            savedUser.getAccountStatus().name(),
            savedUser.isEmailVerified()
        );
    }
}
