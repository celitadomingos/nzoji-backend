package ao.co.nzoji.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import ao.co.nzoji.dto.request.CreateInternalUserRequest;
import ao.co.nzoji.dto.response.UserResponse;
import ao.co.nzoji.service.AdminService;
import jakarta.validation.Valid;

@RestController 
@RequestMapping ("/api/admin/users")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admins")
    public ResponseEntity<UserResponse> createAdmin(
            @Valid @RequestBody CreateInternalUserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createAdmin(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/extensions")
    public ResponseEntity<UserResponse> createExtension(
            @Valid @RequestBody CreateInternalUserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createExtension(request));
    }

}
