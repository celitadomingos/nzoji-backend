package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.UpdateCompanyProfileRequest;
import ao.co.nzoji.dto.response.CompanyProfileResponse;
import ao.co.nzoji.service.CompanyService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/companies")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyController {

    private final CompanyService companyService;

    // =====================================
    // CONSTRUTOR
    // =====================================

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    // =====================================
    // CONSULTAR PERFIL DA EMPRESA
    // =====================================

    @GetMapping("/me")
    public CompanyProfileResponse getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        return companyService.getMyProfile(jwt);
    }

    // =====================================
    // ACTUALIZAR PERFIL DA EMPRESA
    // =====================================

    @PutMapping("/me")
    public CompanyProfileResponse updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody
            UpdateCompanyProfileRequest request) {

        return companyService.updateMyProfile(jwt, request);
    }

    // =====================================
    // CARREGAR LOGÓTIPO DA EMPRESA
    // =====================================

    @PostMapping(
        value = "/me/logo",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public CompanyProfileResponse uploadLogo(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return companyService.uploadLogo(jwt, file);
    }

    // =====================================
    // CARREGAR DOCUMENTO DE REGISTO
    // =====================================

    @PostMapping(
        value = "/me/registration-document",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public CompanyProfileResponse uploadRegistrationDocument(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return companyService.uploadRegistrationDocument(
            jwt,
            file
        );
    }

    // =====================================
    // CARREGAR DOCUMENTO FISCAL
    // =====================================

    @PostMapping(
        value = "/me/nif-document",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public CompanyProfileResponse uploadNifDocument(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return companyService.uploadNifDocument(jwt, file);
    }

    // =====================================
    // SUBMETER PERFIL À EXTENSÃO
    // =====================================

    @PostMapping("/me/submit")
    public CompanyProfileResponse submitForReview(
            @AuthenticationPrincipal Jwt jwt) {

        return companyService.submitForReview(jwt);
    }

    
}
