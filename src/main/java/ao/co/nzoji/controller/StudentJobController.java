package ao.co.nzoji.controller;

import ao.co.nzoji.dto.response.StudentJobResponse;
import ao.co.nzoji.service.StudentJobService;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students/jobs")
@PreAuthorize("hasRole('STUDENT')")
public class StudentJobController {

    private final StudentJobService studentJobService;

    public StudentJobController(
            StudentJobService studentJobService) {

        this.studentJobService = studentJobService;
    }

    // =====================================
    // LISTAR, PESQUISAR E FILTRAR VAGAS
    // =====================================

    @GetMapping
    public List<StudentJobResponse> getAvailableJobs(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) String workMode,
            @RequestParam(required = false) Boolean paid,
            @RequestParam(required = false) Boolean eligibleOnly) {

        return studentJobService.getAvailableJobs(
            jwt,
            search,
            province,
            workMode,
            paid,
            eligibleOnly
        );
    }

    // =====================================
    // CONSULTAR DETALHES
    // =====================================

    @GetMapping("/{id}")
    public StudentJobResponse getJobDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return studentJobService.getJobDetails(jwt, id);
    }
}
