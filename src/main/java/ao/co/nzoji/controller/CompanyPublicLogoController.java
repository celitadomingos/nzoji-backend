
package ao.co.nzoji.controller;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Company;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.repository.CompanyRepository;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/companies")
public class CompanyPublicLogoController {

    private final CompanyRepository companyRepository;
    private final Path uploadRoot;

    public CompanyPublicLogoController(
            CompanyRepository companyRepository,
            @Value("${nzoji.upload.dir:uploads}")
            String uploadDirectory) {

        this.companyRepository = companyRepository;

        this.uploadRoot = Paths.get(uploadDirectory)
            .toAbsolutePath()
            .normalize();
    }

    // =====================================
    // VISUALIZAR LOGÓTIPO PÚBLICO
    // =====================================

    @GetMapping("/{id}/logo")
    public ResponseEntity<Resource> getCompanyLogo(
            @PathVariable Long id) {

        Company company = companyRepository
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Empresa não encontrada."
            ));

        // Apenas empresas aprovadas e activas.
        if (company.getStatus() != ProfileStatus.APPROVED
                || company.getUser().getAccountStatus()
                    != AccountStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Logótipo indisponível."
            );
        }

        String logoPath = company.getLogoPath();

        if (logoPath == null || logoPath.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "A empresa não possui logótipo."
            );
        }

        // O caminho deve ser relativo ao
        // directório configurado para uploads.
        Path relativePath = Paths.get(logoPath);

        if (relativePath.isAbsolute()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Logótipo indisponível."
            );
        }

        Path filePath = uploadRoot
            .resolve(relativePath)
            .normalize();

        if (!filePath.startsWith(uploadRoot)
                || !Files.isRegularFile(filePath)
                || !Files.isReadable(filePath)) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Logótipo não encontrado."
            );
        }

        String filename = filePath
            .getFileName()
            .toString()
            .toLowerCase(Locale.ROOT);

        MediaType contentType;

        if (filename.endsWith(".png")) {
            contentType = MediaType.IMAGE_PNG;

        } else if (filename.endsWith(".jpg")
                || filename.endsWith(".jpeg")) {
            contentType = MediaType.IMAGE_JPEG;

        } else if (filename.endsWith(".webp")) {
            contentType = MediaType.parseMediaType(
                "image/webp"
            );

        } else {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Formato de logótipo não suportado."
            );
        }

        try {
            Resource resource = new PathResource(
                filePath.toRealPath()
            );

            // Impedir acesso a ficheiros fora
            // do directório de uploads.
            if (!filePath.toRealPath()
                    .startsWith(uploadRoot.toRealPath())) {

                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Logótipo indisponível."
                );
            }

            return ResponseEntity.ok()
                .contentType(contentType)
                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "inline"
                )
                .body(resource);

        } catch (java.io.IOException exception) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Logótipo não encontrado."
            );
        }
    }
}
