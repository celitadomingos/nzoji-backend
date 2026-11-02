package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.CreateApplicationRequest;
import ao.co.nzoji.dto.response.ApplicationResponse;
import ao.co.nzoji.dto.response.ApplicationStatusHistoryResponse;
import ao.co.nzoji.service.ApplicationService;

import jakarta.validation.Valid;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students/applications")
@PreAuthorize("hasRole('STUDENT')")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(
            ApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    // =====================================
    // CANDIDATAR-SE A UMA VAGA
    // =====================================

    @PostMapping("/jobs/{jobId}")
    public ResponseEntity<ApplicationResponse> apply(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long jobId,
            @Valid @RequestBody
            CreateApplicationRequest request) {

        ApplicationResponse response =
            applicationService.apply(jwt, jobId, request);

        return ResponseEntity
            .created(URI.create(
                "/api/students/applications/" + response.id()
            ))
            .body(response);
    }

    // =====================================
    // MINHAS CANDIDATURAS
    // =====================================

    @GetMapping
    public List<ApplicationResponse> getMyApplications(
            @AuthenticationPrincipal Jwt jwt) {

        return applicationService.getMyApplications(jwt);
    }

    // =====================================
    // DETALHES DE UMA CANDIDATURA
    // =====================================

    @GetMapping("/{id}")
    public ApplicationResponse getMyApplication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return applicationService.getMyApplication(jwt, id);
    }

    // =====================================
    // HISTÓRICO DA CANDIDATURA
    // =====================================

    @GetMapping("/{id}/history")
    public List<ApplicationStatusHistoryResponse> getMyHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return applicationService.getMyHistory(jwt, id);
    }


    // =====================================
    // RETIRAR CANDIDATURA
    // =====================================

    @PatchMapping("/{id}/withdraw")
    public ApplicationResponse withdrawApplication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return applicationService.withdrawApplication(jwt, id);
    }

}
