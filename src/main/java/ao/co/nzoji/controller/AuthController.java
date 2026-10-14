package ao.co.nzoji.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import ao.co.nzoji.dto.request.RegisterCompanyRequest;
import ao.co.nzoji.dto.request.RegisterStudentRequest;
import ao.co.nzoji.dto.response.RegisterResponse;
import ao.co.nzoji.service.AuthService;
import jakarta.validation.Valid;


public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/student")
    public ResponseEntity<RegisterResponse> registerStudent(
            @Valid @RequestBody RegisterStudentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerStudent(request));
    }

    @PostMapping("/register/company")
    public ResponseEntity<RegisterResponse> registerCompany(
            @Valid @RequestBody RegisterCompanyRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerCompany(request));
    }
}
