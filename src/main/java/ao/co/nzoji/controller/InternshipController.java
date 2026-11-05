package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.CreateInternshipRequest;
import ao.co.nzoji.dto.request.InternshipDecisionRequest;
import ao.co.nzoji.dto.response.InternshipResponse;
import ao.co.nzoji.model.InternshipStatus;
import ao.co.nzoji.service.InternshipService;

import jakarta.validation.Valid;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/extension/internships")
@PreAuthorize("hasRole('EXTENSION')")
public class InternshipController {

    private final InternshipService internshipService;

    public InternshipController(
            InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    // =====================================
    // LISTAR ESTÁGIOS
    // =====================================

    @GetMapping
    public List<InternshipResponse> getAll(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            InternshipStatus status) {

        return internshipService.getAll(jwt, status);
    }

    // =====================================
    // CONSULTAR DETALHES
    // =====================================

    @GetMapping("/{id}")
    public InternshipResponse getById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return internshipService.getById(jwt, id);
    }

    // =====================================
    // CONFIRMAR FORMALIZAÇÃO EXTERNA
    // =====================================

    @PatchMapping("/{id}/confirm-formalization")
    public InternshipResponse confirmFormalization(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return internshipService.confirmFormalization(
            jwt,
            id
        );
    }

    // =====================================
    // CANCELAR ESTÁGIO
    // =====================================

    @PatchMapping("/{id}/cancel")
    public InternshipResponse cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            InternshipDecisionRequest request) {

        return internshipService.cancel(
            jwt,
            id,
            request
        );
    }
}
