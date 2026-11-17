package ao.co.nzoji.controller;

import ao.co.nzoji.dto.response.ApplicationResponse;
import ao.co.nzoji.dto.response.ApplicationStatusHistoryResponse;
import ao.co.nzoji.service.ApplicationService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/extension/applications")
@PreAuthorize("hasRole('EXTENSION')")
public class ExtensionApplicationController {
    private final ApplicationService applications;
    public ExtensionApplicationController(ApplicationService applications) {
        this.applications = applications;
    }
    @GetMapping
    public List<ApplicationResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return applications.getExtensionApplications(jwt);
    }
    @GetMapping("/{id}/history")
    public List<ApplicationStatusHistoryResponse> history(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return applications.getExtensionApplicationHistory(jwt, id);
    }
}
