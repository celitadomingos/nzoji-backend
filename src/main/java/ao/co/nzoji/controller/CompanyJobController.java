
package ao.co.nzoji.controller;

// =====================================
// DTOs
// =====================================

import ao.co.nzoji.dto.request.CreateJobRequest;
import ao.co.nzoji.dto.request.UpdateJobRequest;
import ao.co.nzoji.dto.response.JobResponse;

// =====================================
// SERVIÇO
// =====================================

import ao.co.nzoji.service.JobService;

// =====================================
// VALIDAÇÃO
// =====================================

import jakarta.validation.Valid;

// =====================================
// JAVA
// =====================================

import java.net.URI;
import java.util.List;

// =====================================
// SPRING BOOT
// =====================================

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

// =====================================
// CONTROLLER DAS VAGAS DA EMPRESA
// =====================================

@RestController
@RequestMapping("/api/companies/jobs")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyJobController {

    private final JobService jobService;

    // =====================================
    // CONSTRUTOR
    // =====================================

    public CompanyJobController(JobService jobService) {
        this.jobService = jobService;
    }

    // =====================================
    // LISTAR MINHAS VAGAS
    // =====================================

    @GetMapping
    public List<JobResponse> getMyJobs(
            @AuthenticationPrincipal Jwt jwt) {

        return jobService.getMyJobs(jwt);
    }

    // =====================================
    // CONSULTAR UMA VAGA
    // =====================================

    @GetMapping("/{id}")
    public JobResponse getMyJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return jobService.getMyJob(jwt, id);
    }

    // =====================================
    // CRIAR VAGA
    // =====================================

    @PostMapping
    public ResponseEntity<JobResponse> createJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateJobRequest request) {

        JobResponse response =
            jobService.createJob(jwt, request);

        return ResponseEntity
            .created(
                URI.create(
                    "/api/companies/jobs/" + response.id()
                )
            )
            .body(response);
    }

    // =====================================
    // ACTUALIZAR UMA VAGA
    // =====================================

    @PutMapping("/{id}")
    public JobResponse updateJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody UpdateJobRequest request) {

        return jobService.updateJob(
            jwt,
            id,
            request
        );
    }

    // =====================================
    // SUBMETER VAGA PARA VALIDAÇÃO
    // =====================================

    @PostMapping("/{id}/submit")
    public JobResponse submitJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return jobService.submitJob(
            jwt,
            id
        );
    }
}
