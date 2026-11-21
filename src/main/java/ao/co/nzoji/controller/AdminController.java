package ao.co.nzoji.controller;

import org.apache.tomcat.util.http.parser.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.core.io.Resource;

import ao.co.nzoji.dto.request.CreateInternalUserRequest;
import ao.co.nzoji.dto.request.UpdateAdminRequest;
import ao.co.nzoji.dto.response.AdminResponse;
import ao.co.nzoji.dto.response.UserResponse;
import ao.co.nzoji.service.AdminService;


import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // =====================================
    // CRIAR ADMINISTRADOR
    // =====================================

    @PostMapping("/admins")
    public ResponseEntity<UserResponse> createAdmin(
            @Valid @RequestBody CreateInternalUserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createAdmin(request));
    }

    // =====================================
    // CRIAR UTILIZADOR DA EXTENSÃO
    // =====================================

    @PostMapping("/extensions")
    public ResponseEntity<UserResponse> createExtension(
            @Valid @RequestBody CreateInternalUserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createExtension(request));
    }

    // =====================================
    // CONSULTAR O MEU PERFIL
    // =====================================

    @GetMapping("/me")
    public ResponseEntity<AdminResponse> getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                adminService.getMyProfile(jwt)
        );
    }

    // =====================================
    // ACTUALIZAR O MEU PERFIL
    // =====================================

    @PutMapping("/me")
    public ResponseEntity<AdminResponse> updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateAdminRequest request) {

        return ResponseEntity.ok(
                adminService.updateMyProfile(jwt, request)
        );
    }

    
    // =====================================
    // CARREGAR OU SUBSTITUIR FOTOGRAFIA
    // =====================================

    @PostMapping(
            value = "/me/photo",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<AdminResponse> uploadMyPhoto(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {

        return ResponseEntity.ok(
                adminService.uploadMyPhoto(jwt, file)
        );
    }

    // =====================================
    // REMOVER FOTOGRAFIA
    // =====================================

    @DeleteMapping ("/me/photo")
    public ResponseEntity<AdminResponse> deleteMyPhoto(
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                adminService.deleteMyPhoto(jwt)
        );
    }

         // =====================================
        // CONSULTAR A MINHA FOTOGRAFIA
        // =====================================

        @GetMapping("/me/photo")
        public ResponseEntity<Resource> getMyPhoto(
                @AuthenticationPrincipal Jwt jwt) {

        return adminService.getMyPhoto(jwt);
        }
    
}
