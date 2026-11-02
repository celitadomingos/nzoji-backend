package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.ValidationDecisionRequest;
import ao.co.nzoji.dto.response.CompanyValidationHistoryResponse;
import ao.co.nzoji.dto.response.CompanyValidationResponse;
import ao.co.nzoji.dto.response.StudentValidationResponse;
import ao.co.nzoji.dto.response.ValidationHistoryResponse;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.service.ValidationService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/extension/validation")
@PreAuthorize("hasRole('EXTENSION')")
public class ValidationController {

    private final ValidationService validationService;

    public ValidationController(
            ValidationService validationService) {
        this.validationService = validationService;
    }

    // LISTAR ESTUDANTES
    @GetMapping("/students")
    public List<StudentValidationResponse> getStudents(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            ProfileStatus status) {

        return validationService.getStudents(jwt, status);
    }

    // CONSULTAR UM ESTUDANTE
    @GetMapping("/students/{id}")
    public StudentValidationResponse getStudent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getStudent(jwt, id);
    }

    // APROVAR ESTUDANTE
    @PatchMapping("/students/{id}/approve")
    public StudentValidationResponse approveStudent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.approveStudent(jwt, id);
    }

    // REJEITAR ESTUDANTE
    @PatchMapping("/students/{id}/reject")
    public StudentValidationResponse rejectStudent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            ValidationDecisionRequest request) {

        return validationService.rejectStudent(
            jwt, id, request.reason()
        );
    }

    // SOLICITAR CORRECÇÕES
    @PatchMapping("/students/{id}/corrections")
    public StudentValidationResponse requestCorrections(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            ValidationDecisionRequest request) {

        return validationService.requestCorrections(
            jwt, id, request.reason()
        );
    }


    // HISTÓRICO DE VALIDAÇÃO DO ESTUDANTE
   

    @GetMapping("/students/{id}/history")
    public List<ValidationHistoryResponse> getStudentHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getStudentHistory(jwt, id);
    }


    // =====================================
    // LISTAR EMPRESAS
    // =====================================

    @GetMapping("/companies")
    public List<CompanyValidationResponse> getCompanies(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            ProfileStatus status) {

        return validationService.getCompanies(jwt, status);
    }

    // =====================================
    // CONSULTAR EMPRESA
    // =====================================

    @GetMapping("/companies/{id}")
    public CompanyValidationResponse getCompany(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getCompany(jwt, id);
    }

    // =====================================
    // APROVAR EMPRESA
    // =====================================

    @PatchMapping("/companies/{id}/approve")
    public CompanyValidationResponse approveCompany(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.approveCompany(jwt, id);
    }

    // =====================================
    // REJEITAR EMPRESA
    // =====================================

    @PatchMapping("/companies/{id}/reject")
    public CompanyValidationResponse rejectCompany(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            ValidationDecisionRequest request) {

        return validationService.rejectCompany(
            jwt, id, request.reason()
        );
    }

    // =====================================
    // SOLICITAR CORRECÇÕES
    // =====================================

    @PatchMapping("/companies/{id}/corrections")
    public CompanyValidationResponse requestCompanyCorrections(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody
            ValidationDecisionRequest request) {

        return validationService.requestCompanyCorrections(
            jwt, id, request.reason()
        );
    }

    // =====================================
    // HISTÓRICO DA EMPRESA
    // =====================================

    @GetMapping("/companies/{id}/history")
    public List<CompanyValidationHistoryResponse> getCompanyHistory(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return validationService.getCompanyHistory(jwt, id);
    }


}