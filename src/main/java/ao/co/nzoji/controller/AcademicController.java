package ao.co.nzoji.controller;
import ao.co.nzoji.service.AcademicService;
import ao.co.nzoji.service.AcademicService.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import java.util.List;
@RestController
public class AcademicController {
    private final AcademicService service;
    public AcademicController(AcademicService service) { this.service=service; }
    @GetMapping("/api/academic/courses") public List<Entry> courses() { return service.courses(false); }
    @GetMapping("/api/academic/departments") public List<Entry> departments() { return service.departments(false); }
    @GetMapping("/api/admin/academic/courses") @PreAuthorize("hasRole('ADMIN')") public List<Entry> allCourses() { return service.courses(true); }
    @GetMapping("/api/admin/academic/departments") @PreAuthorize("hasRole('ADMIN')") public List<Entry> allDepartments() { return service.departments(true); }
    @PostMapping("/api/admin/academic/courses") @PreAuthorize("hasRole('ADMIN')") public Entry createCourse(@Valid @RequestBody Input in) { return service.saveCourse(null,in); }
    @PutMapping("/api/admin/academic/courses/{id}") @PreAuthorize("hasRole('ADMIN')") public Entry updateCourse(@PathVariable Long id,@Valid @RequestBody Input in) { return service.saveCourse(id,in); }
    @PostMapping("/api/admin/academic/departments") @PreAuthorize("hasRole('ADMIN')") public Entry createDepartment(@Valid @RequestBody Input in) { return service.saveDepartment(null,in); }
    @PutMapping("/api/admin/academic/departments/{id}") @PreAuthorize("hasRole('ADMIN')") public Entry updateDepartment(@PathVariable Long id,@Valid @RequestBody Input in) { return service.saveDepartment(id,in); }
}
