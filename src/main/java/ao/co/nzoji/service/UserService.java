package ao.co.nzoji.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import ao.co.nzoji.dto.request.UpdateUserRequest;
import ao.co.nzoji.dto.request.UpdateMyProfileRequest;
import ao.co.nzoji.dto.response.UserResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.UserRepository;

@Service 
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional (readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {

        User user = findUser(id);

        String email = request.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (!user.getEmail().equals(email)
                && userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Já existe uma conta com este email."
            );
        }

        user.setName(request.name().trim());
        user.setEmail(email);

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = findUser(id);
        userRepository.delete(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Utilizador não encontrado."
            ));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole().name(),
            user.getAccountStatus().name(),
            user.isEmailVerified()
        );
    }

    @Transactional
    public UserResponse changeUserStatus(
            Long id,
            AccountStatus status) {

        User user = findUser(id);

        user.setAccountStatus(status);

        return toResponse(userRepository.save(user));
    }


@Transactional(readOnly = true)
public UserResponse getMyProfile(Authentication authentication) {

    User user = getAuthenticatedUser(authentication);

    return toResponse(user);
}

@Transactional
public UserResponse updateMyProfile(
        Authentication authentication,
        UpdateMyProfileRequest request) {

    User user = getAuthenticatedUser(authentication);

    // Por enquanto, permite alterar apenas o nome.
    // A alteração do e-mail terá um processo
    // próprio de confirmação.

    if (request.name() == null ||
            request.name().isBlank()) {

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O nome é obrigatório."
        );
    }

    user.setName(request.name().trim());

    User savedUser = userRepository.save(user);

    return toResponse(savedUser);
}

    private User getAuthenticatedUser(Authentication authentication) {

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticação inválida."
            );
        }

        String email = jwtAuth.getToken().getSubject();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizador não encontrado."
                ));
    }

}
