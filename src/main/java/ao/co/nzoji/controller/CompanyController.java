
package ao.co.nzoji.controller;

import ao.co.nzoji.dto.request.UpdateCompanyProfileRequest;
import ao.co.nzoji.dto.response.CompanyProfileResponse;
import ao.co.nzoji.service.CompanyService;

import jakarta.validation.Valid;

import java.util.Locale;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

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

        return companyService.updateMyProfile(
            jwt,
            request
        );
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

        return companyService.uploadLogo(
            jwt,
            file
        );
    }

    // =====================================
    // VISUALIZAR LOGÓTIPO DA EMPRESA
    // =====================================

    @GetMapping("/me/logo")
    public ResponseEntity<Resource> getMyLogo(
            @AuthenticationPrincipal Jwt jwt) {

        Resource resource = companyService.getMyLogo(jwt);

        String filename = resource.getFilename();

        if (filename == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Logótipo não encontrado."
            );
        }

        String lowerName =
            filename.toLowerCase(Locale.ROOT);

        MediaType contentType;

        if (lowerName.endsWith(".png")) {
            contentType = MediaType.IMAGE_PNG;

        } else if (lowerName.endsWith(".jpg")
                || lowerName.endsWith(".jpeg")) {
            contentType = MediaType.IMAGE_JPEG;

        } else if (lowerName.endsWith(".webp")) {
            contentType = MediaType.parseMediaType(
                "image/webp"
            );

        } else {
            throw new ResponseStatusException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Formato de imagem não suportado."
            );
        }

        return ResponseEntity.ok()
            .contentType(contentType)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "inline"
            )
            .body(resource);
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
    // VISUALIZAR CERTIDÃO COMERCIAL
    // =====================================

    @GetMapping(
        value = "/me/registration-document",
        produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<Resource> getMyRegistrationDocument(
            @AuthenticationPrincipal Jwt jwt) {

        Resource resource =
            companyService.getMyRegistrationDocument(jwt);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "inline"
            )
            .body(resource);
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

        return companyService.uploadNifDocument(
            jwt,
            file
        );
    }

    // =====================================
    // VISUALIZAR DOCUMENTO DE NIF
    // =====================================

    @GetMapping(
        value = "/me/nif-document",
        produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<Resource> getMyNifDocument(
            @AuthenticationPrincipal Jwt jwt) {

        Resource resource =
            companyService.getMyNifDocument(jwt);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "inline"
            )
            .body(resource);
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
