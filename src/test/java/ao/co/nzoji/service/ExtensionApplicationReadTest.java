package ao.co.nzoji.service;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExtensionApplicationReadTest {
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final ApplicationStatusHistoryRepository history = mock(ApplicationStatusHistoryRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final User user = new User();
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "none").subject("extension@nzoji.test").build();
    private final ApplicationService service = new ApplicationService(applications, history,
        mock(StudentRepository.class), mock(JobRepository.class), users,
        mock(NotificationService.class), mock(JobEligibilityService.class), mock(InternshipRepository.class));

    @BeforeEach
    void setup() {
        user.setRole(Role.EXTENSION);
        user.setAccountStatus(AccountStatus.ACTIVE);
        when(users.findByEmail(jwt.getSubject())).thenReturn(Optional.of(user));
    }

    @Test
    void requiresAuthentication() {
        assertEquals(401, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplications(null)).getStatusCode().value());
        verifyNoInteractions(applications, history);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "EXTENSION", mode = EnumSource.Mode.EXCLUDE)
    void rejectsOtherRolesForBothReadOperations(Role role) {
        user.setRole(role);
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplications(jwt)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplicationHistory(jwt, 1L)).getStatusCode().value());
        verifyNoInteractions(applications, history);
    }

    @ParameterizedTest
    @EnumSource(value = AccountStatus.class, names = "ACTIVE", mode = EnumSource.Mode.EXCLUDE)
    void rejectsInactiveExtensionAccounts(AccountStatus status) {
        user.setAccountStatus(status);
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplications(jwt)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplicationHistory(jwt, 1L)).getStatusCode().value());
        verifyNoInteractions(applications, history);
    }

    @Test
    void activeExtensionCanReadListAndHistory() {
        var sort = Sort.by(Sort.Direction.DESC, "submittedAt");
        when(applications.findAll(sort)).thenReturn(List.of());
        when(applications.existsById(1L)).thenReturn(true);
        when(history.findByApplicationIdOrderByCreatedAtAscIdAsc(1L)).thenReturn(List.of());
        assertTrue(service.getExtensionApplications(jwt).isEmpty());
        assertTrue(service.getExtensionApplicationHistory(jwt, 1L).isEmpty());
        verify(applications).findAll(sort);
        verify(history).findByApplicationIdOrderByCreatedAtAscIdAsc(1L);
    }

    @Test
    void missingApplicationReturnsNotFound() {
        assertEquals(404, assertThrows(ResponseStatusException.class,
            () -> service.getExtensionApplicationHistory(jwt, 99L)).getStatusCode().value());
        verifyNoInteractions(history);
    }
}
