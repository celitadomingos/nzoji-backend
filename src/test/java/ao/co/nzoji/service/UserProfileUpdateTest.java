package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.UpdateMyProfileRequest;
import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserProfileUpdateTest {
    @Test
    void updatesNameWithoutChangingEmailRoleOrAccountStatus() {
        var repository = mock(UserRepository.class);
        var user = new User();
        user.setName("Nome anterior");
        user.setEmail("extension@nzoji.test");
        user.setRole(Role.EXTENSION);
        user.setAccountStatus(AccountStatus.ACTIVE);
        var auth = new JwtAuthenticationToken(Jwt.withTokenValue("test")
            .header("alg", "none").subject(user.getEmail()).build());
        when(repository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(repository.save(user)).thenReturn(user);
        var response = new UserService(repository).updateMyProfile(auth, new UpdateMyProfileRequest("  Ana Manuel  "));
        assertEquals("Ana Manuel", response.name());
        assertEquals("extension@nzoji.test", response.email());
        assertEquals("EXTENSION", response.role());
        assertEquals("ACTIVE", response.accountStatus());
    }

    @Test
    void refusesBlankNameWithoutSaving() {
        var repository = mock(UserRepository.class);
        var user = new User();
        var auth = new JwtAuthenticationToken(Jwt.withTokenValue("test")
            .header("alg", "none").subject("extension@nzoji.test").build());
        when(repository.findByEmail("extension@nzoji.test")).thenReturn(Optional.of(user));
        var error = assertThrows(ResponseStatusException.class,
            () -> new UserService(repository).updateMyProfile(auth, new UpdateMyProfileRequest("  ")));
        assertEquals(400, error.getStatusCode().value());
        verify(repository, never()).save(any());
    }
}
