package ao.co.nzoji.controller;
import ao.co.nzoji.dto.response.StudentJobResponse;
import ao.co.nzoji.service.StudentJobService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;
import java.util.Comparator;
@RestController
@RequestMapping("/api/students/me/recommended-jobs")
@PreAuthorize("hasRole('STUDENT')")
public class JobRecommendationController {
    private final StudentJobService service;
    public JobRecommendationController(StudentJobService service) {this.service=service;}
    @GetMapping public List<StudentJobResponse> recommendations(@AuthenticationPrincipal Jwt jwt) {
        return service.getAvailableJobs(jwt,null,null,null,null,true).stream()
            .filter(j -> j.eligible() && !j.alreadyApplied() && j.compatibilityScore()!=null)
            .sorted(Comparator.comparing(StudentJobResponse::compatibilityScore).reversed().thenComparing(StudentJobResponse::id)).toList();
    }
}
