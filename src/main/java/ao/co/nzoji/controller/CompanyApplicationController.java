package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.UpdateApplicationStatusRequest;
import ao.co.nzoji.dto.response.ApplicationResponse;
import ao.co.nzoji.dto.response.ApplicationStatusHistoryResponse;
import ao.co.nzoji.service.CompanyApplicationService;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies/applications")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyApplicationController {

    private final CompanyApplicationService applicationService;

    public CompanyApplicationController(
            CompanyApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    // LISTAR TODAS AS CANDIDATURAS DA EMPRESA
    @GetMapping
    public List<ApplicationResponse> getApplications(
            @AuthenticationPrincipal Jwt jwt) {

        return applicationService.getApplications(jwt);
    }

    // LISTAR CANDIDATURAS DE UMA VAGA
    @GetMapping("/jobs/{jobId}")
    public List<ApplicationResponse> getJobApplications(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long jobId) {

        return applicationService.getJobApplications(jwt, jobId);
    }

    // CONSULTAR CANDIDATURA
    @GetMapping("/{id}")
    public ApplicationResponse getApplication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return applicationService.getApplication(jwt, id);
    }

    // ACTUALIZAR ESTADO
    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {

        return applicationService.updateStatus(jwt, id, request);
    }

    // CONSULTAR HISTÓRICO
    @GetMapping("/{id}/history")
    public List<ApplicationStatusHistoryResponse> getHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return applicationService.getHistory(jwt, id);
    }
}
