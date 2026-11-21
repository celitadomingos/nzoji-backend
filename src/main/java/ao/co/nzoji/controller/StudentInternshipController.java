package ao.co.nzoji.controller;

import ao.co.nzoji.dto.response.InternshipResponse;
import ao.co.nzoji.service.StudentInternshipService;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students/internships")
@PreAuthorize("hasRole('STUDENT')")
public class StudentInternshipController {

    private final StudentInternshipService internshipService;

    public StudentInternshipController(
            StudentInternshipService internshipService) {

        this.internshipService = internshipService;
    }

    // =====================================
    // LISTAR OS MEUS ESTÁGIOS
    // =====================================

    @GetMapping
    public List<InternshipResponse> getMyInternships(
            @AuthenticationPrincipal Jwt jwt) {

        return internshipService.getMyInternships(jwt);
    }

    // =====================================
    // CONSULTAR DETALHES DO MEU ESTÁGIO
    // =====================================

    @GetMapping("/{id}")
    public InternshipResponse getMyInternship(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return internshipService.getMyInternship(
            jwt,
            id
        );
    }
}
