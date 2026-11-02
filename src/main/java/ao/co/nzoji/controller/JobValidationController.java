package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.ValidationDecisionRequest;
import ao.co.nzoji.dto.response.JobResponse;
import ao.co.nzoji.dto.response.JobValidationHistoryResponse;
import ao.co.nzoji.model.JobStatus;
import ao.co.nzoji.service.JobValidationService;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/extension/jobs")
@PreAuthorize("hasRole('EXTENSION')")
public class JobValidationController {

    private final JobValidationService validationService;

    public JobValidationController(
            JobValidationService validationService) {

        this.validationService = validationService;
    }

    // =====================================
    // LISTAR VAGAS
    // =====================================

    @GetMapping
    public List<JobResponse> getJobs(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) JobStatus status) {

        return validationService.getJobs(jwt, status);
    }

    // =====================================
    // CONSULTAR VAGA
    // =====================================

    @GetMapping("/{id}")
    public JobResponse getJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getJob(jwt, id);
    }

    // =====================================
    // APROVAR VAGA
    // =====================================

    @PatchMapping("/{id}/approve")
    public JobResponse approveJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.approveJob(jwt, id);
    }

    // =====================================
    // REJEITAR VAGA
    // =====================================

    @PatchMapping("/{id}/reject")
    public JobResponse rejectJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody ValidationDecisionRequest request) {

        return validationService.rejectJob(
            jwt,
            id,
            request.reason()
        );
    }

    // =====================================
    // SOLICITAR CORRECÇÕES
    // =====================================

    @PatchMapping("/{id}/corrections")
    public JobResponse requestCorrections(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody ValidationDecisionRequest request) {

        return validationService.requestCorrections(
            jwt,
            id,
            request.reason()
        );
    }

    // =====================================
    // HISTÓRICO DA VAGA
    // =====================================

    @GetMapping("/{id}/history")
    public List<JobValidationHistoryResponse> getHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getHistory(jwt, id);
    }
}
