package ao.co.nzoji.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ao.co.nzoji.dto.request.LoginRequest;
import ao.co.nzoji.dto.request.RegisterCompanyRequest;
import ao.co.nzoji.dto.request.RegisterStudentRequest;
import ao.co.nzoji.dto.response.LoginResponse;
import ao.co.nzoji.dto.response.RegisterResponse;
import ao.co.nzoji.service.AuthService;
import jakarta.validation.Valid;

@RestController 
@RequestMapping ("/api/auth")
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

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(
            authService.login(request)
        );
    }
}
