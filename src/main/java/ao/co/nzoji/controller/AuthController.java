package ao.co.nzoji.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ao.co.nzoji.dto.request.ChangePasswordRequest;
import ao.co.nzoji.dto.request.ForgotPasswordRequest;
import ao.co.nzoji.dto.request.LoginRequest;
import ao.co.nzoji.dto.request.RegisterCompanyRequest;
import ao.co.nzoji.dto.request.RegisterStudentRequest;
import ao.co.nzoji.dto.request.ResetPasswordRequest;
import ao.co.nzoji.dto.response.LoginResponse;
import ao.co.nzoji.dto.response.RegisterResponse;
import ao.co.nzoji.service.AuthService;
import ao.co.nzoji.service.PasswordService;
import jakarta.validation.Valid;


@RestController 
@RequestMapping ("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordService passwordService;

    public AuthController(AuthService authService, PasswordService passwordService) {
        this.authService = authService;
        this.passwordService = passwordService;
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


    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            JwtAuthenticationToken authentication,
            @Valid @RequestBody ChangePasswordRequest request) {

        passwordService.changePassword(
            authentication.getToken().getSubject(),
            request
        );

        return ResponseEntity.noContent().build();
    }


    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordService.forgotPassword(request);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordService.resetPassword(request);

        return ResponseEntity.noContent().build();
    }


}
