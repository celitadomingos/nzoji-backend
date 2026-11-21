package ao.co.nzoji.service;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentDocumentUpdateTest {
    @ParameterizedTest
    @EnumSource(ProfileStatus.class)
    void documentUploadsRespectProfileStatus(ProfileStatus status) {
        var profiles = mock(StudentRepository.class);
        var users = mock(UserRepository.class);
        var storage = mock(FileStorageService.class);
        var service = new StudentService(profiles, users,
            mock(StudentProfileValidationService.class), storage, mock(ValidationRepository.class), mock(NotificationService.class), mock(AcademicService.class));
        var user = new User();
        user.setId(1L);
        user.setRole(Role.STUDENT);
        user.setAccountStatus(AccountStatus.ACTIVE);
        var profile = new Student();
        profile.setUser(user);
        var jwt = Jwt.withTokenValue("test").header("alg", "none")
            .subject("user@example.com").build();
        var file = mock(MultipartFile.class);
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(profiles.findById(1L)).thenReturn(Optional.of(profile));
        when(profiles.save(profile)).thenReturn(profile);
        boolean allowed = status == ProfileStatus.APPROVED
            || status == ProfileStatus.INCOMPLETE
            || status == ProfileStatus.CORRECTION_REQUIRED;
        profile.setStatus(status);
        if (allowed) {
            assertDoesNotThrow(() -> service.uploadProfileImage(jwt, file));
            assertEquals(status == ProfileStatus.CORRECTION_REQUIRED
                ? ProfileStatus.INCOMPLETE : status, profile.getStatus());
        } else {
            var error = assertThrows(ResponseStatusException.class,
                () -> service.uploadProfileImage(jwt, file));
            assertEquals(403, error.getStatusCode().value());
        }
        profile.setStatus(status);
        if (allowed) {
            assertDoesNotThrow(() -> service.uploadCv(jwt, file));
            assertEquals(status == ProfileStatus.CORRECTION_REQUIRED
                ? ProfileStatus.INCOMPLETE : status, profile.getStatus());
        } else {
            var error = assertThrows(ResponseStatusException.class,
                () -> service.uploadCv(jwt, file));
            assertEquals(403, error.getStatusCode().value());
        }
        profile.setStatus(status);
        if (allowed) {
            assertDoesNotThrow(() -> service.uploadEnrollmentProof(jwt, file));
            assertEquals(status == ProfileStatus.CORRECTION_REQUIRED
                ? ProfileStatus.INCOMPLETE : status, profile.getStatus());
        } else {
            var error = assertThrows(ResponseStatusException.class,
                () -> service.uploadEnrollmentProof(jwt, file));
            assertEquals(403, error.getStatusCode().value());
        }
        if (!allowed) {
            verifyNoInteractions(storage);
            verify(profiles, never()).save(any());
        }
    }
}
