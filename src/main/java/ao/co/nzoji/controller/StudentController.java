
package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.UpdateStudentProfileRequest;
import ao.co.nzoji.dto.response.StudentProfileResponse;
import ao.co.nzoji.service.StudentService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaTypeFactory;

@RestController
@RequestMapping("/api/students")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // =====================================
    // CONSULTAR O MEU PERFIL
    // =====================================

    @GetMapping("/me")
    public StudentProfileResponse getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        return studentService.getMyProfile(jwt);
    }

    // =====================================
    // ACTUALIZAR O MEU PERFIL
    // =====================================

    @PutMapping("/me")
    public StudentProfileResponse updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody
            UpdateStudentProfileRequest request) {

        return studentService.updateMyProfile(jwt, request);
    }

    // =====================================
    // CARREGAR FOTOGRAFIA
    // =====================================

    @PostMapping(
        value = "/me/image",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public StudentProfileResponse uploadImage(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return studentService.uploadProfileImage(jwt, file);
    }

    // =====================================
    // CARREGAR CURRICULUM VITAE
    // =====================================

    @PostMapping(
        value = "/me/cv",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public StudentProfileResponse uploadCv(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return studentService.uploadCv(jwt, file);
    }

    // =====================================
    // CARREGAR COMPROVATIVO ACADÉMICO
    // =====================================

    @PostMapping(
        value = "/me/enrollment-proof",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public StudentProfileResponse uploadEnrollmentProof(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return studentService.uploadEnrollmentProof(jwt, file);
    }

    // =====================================
    // SUBMETER À EXTENSÃO
    // =====================================

    @PostMapping("/me/submit")
    public StudentProfileResponse submitForReview(
            @AuthenticationPrincipal Jwt jwt) {

        return studentService.submitForReview(jwt);
    }


    @GetMapping("/me/{documentType}")
    public ResponseEntity<Resource> getMyFile(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String documentType) {

        Resource resource = studentService.getMyFile(
                jwt,
                documentType
        );

        return ResponseEntity.ok()
                .contentType(
                    MediaTypeFactory.getMediaType(resource)
                        .orElse(MediaType.APPLICATION_OCTET_STREAM)
                )
                .body(resource);
    }

    
}
