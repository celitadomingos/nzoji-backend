package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.CreateInternshipRequest;
import ao.co.nzoji.dto.request.InternshipDecisionRequest;
import ao.co.nzoji.dto.request.UpdateInternshipDetailsRequest;
import ao.co.nzoji.dto.response.InternshipResponse;
import ao.co.nzoji.service.CompanyInternshipService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ao.co.nzoji.dto.request.CreateInternshipRequest;

@RestController
@RequestMapping("/api/companies/internships")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyInternshipController {

    private final CompanyInternshipService internshipService;

    public CompanyInternshipController(
            CompanyInternshipService internshipService) {

        this.internshipService = internshipService;
    }

    // =====================================
    // LISTAR ESTÁGIOS DA EMPRESA
    // =====================================

    @GetMapping
    public List<InternshipResponse> getMyInternships(
            @AuthenticationPrincipal Jwt jwt) {

        return internshipService.getMyInternships(jwt);
    }

    // =====================================
    // CONSULTAR DETALHES DE UM ESTÁGIO
    // =====================================

    @GetMapping("/{id}")
    public InternshipResponse getMyInternship(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return internshipService.getMyInternship(jwt, id);
    }

    // =====================================
    // ACTUALIZAR CONDIÇÕES DO ESTÁGIO
    // =====================================

    @PutMapping("/{id}/details")
    public InternshipResponse updateDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            UpdateInternshipDetailsRequest request) {

        return internshipService.updateDetails(
            jwt,
            id,
            request
        );
    }

    // =====================================
    // CONFIRMAR INÍCIO
    // =====================================

    @PatchMapping("/{id}/start")
    public InternshipResponse start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            InternshipDecisionRequest request) {

        return internshipService.start(
            jwt,
            id,
            request
        );
    }

    // =====================================
    // REGISTAR CONCLUSÃO
    // =====================================

    @PatchMapping("/{id}/complete")
    public InternshipResponse complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            InternshipDecisionRequest request) {

        return internshipService.complete(
            jwt,
            id,
            request
        );
    }

    // =====================================
    // REGISTAR ESTÁGIO
    // =====================================

    @PostMapping("/applications/{applicationId}")
    public ResponseEntity<InternshipResponse> createInternship(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long applicationId,
            @Valid @RequestBody CreateInternshipRequest request) {

        InternshipResponse response =
            internshipService.createInternship(
                jwt,
                applicationId,
                request
            );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }
}
