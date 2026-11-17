package ao.co.nzoji.service;
import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service
@Transactional
public class AcademicService {
    private final CourseRepository courses;
    private final DepartmentRepository departments;
    public AcademicService(CourseRepository courses, DepartmentRepository departments) {
        this.courses=courses; this.departments=departments;
    }
    public record Entry(Long id, String name, String code, boolean active, Long departmentId,
        String departmentName, java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt) {}
    public record Input(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=150) String name,
        @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Pattern(regexp="[A-Za-z0-9_-]{1,40}") String code,
        @jakarta.validation.constraints.NotNull Boolean active, Long departmentId) {}
    Entry entry(Department d) { return new Entry(d.getId(),d.getName(),d.getCode(),d.isActive(),null,null,d.getCreatedAt(),d.getUpdatedAt()); }
    Entry entry(Course c) { return new Entry(c.getId(),c.getName(),c.getCode(),c.isActive(),c.getDepartment().getId(),c.getDepartment().getName(),c.getCreatedAt(),c.getUpdatedAt()); }
    @Transactional(readOnly=true)
    public List<Entry> courses(boolean all) { return courses.findAll().stream().filter(c -> all || (c.isActive() && c.getDepartment().isActive())).sorted(Comparator.comparing(Course::getName)).map(this::entry).toList(); }
    @Transactional(readOnly=true)
    public List<Entry> departments(boolean all) { return departments.findAll().stream().filter(d -> all || d.isActive()).sorted(Comparator.comparing(Department::getName)).map(this::entry).toList(); }
    public Entry saveDepartment(Long id, Input in) {
        Long key=id==null ? -1L:id;
        if(departments.existsByCodeIgnoreCaseAndIdNot(in.code().trim(),key) || departments.existsByNameIgnoreCaseAndIdNot(in.name().trim(),key)) throw conflict();
        Department d=id==null ? new Department(): departments.findById(id).orElseThrow(this::missing);
        d.setName(in.name().trim()); d.setCode(in.code().trim().toUpperCase(Locale.ROOT)); d.setActive(in.active());
        return entry(departments.saveAndFlush(d));
    }
    public Entry saveCourse(Long id, Input in) {
        Long key=id==null ? -1L:id;
        if(courses.existsByCodeIgnoreCaseAndIdNot(in.code().trim(),key) || courses.existsByNameIgnoreCaseAndIdNot(in.name().trim(),key)) throw conflict();
        if(in.departmentId()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona o departamento.");
        Department d=departments.findById(in.departmentId()).orElseThrow(this::missing);
        if(in.active() && !d.isActive()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"O departamento está inactivo.");
        Course c=id==null ? new Course(): courses.findById(id).orElseThrow(this::missing);
        c.setName(in.name().trim()); c.setCode(in.code().trim().toUpperCase(Locale.ROOT)); c.setActive(in.active()); c.setDepartment(d);
        return entry(courses.saveAndFlush(c));
    }
    public Course resolve(String name, Course previous) {
        if(name==null || name.isBlank()) return null;
        Course c=courses.findByNameIgnoreCase(name.trim()).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona um curso cadastrado."));
        if((!c.isActive() || !c.getDepartment().isActive()) && (previous==null || !c.getId().equals(previous.getId())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"O curso está inactivo.");
        return c;
    }
    public void assign(Student s, String name) {
        Course c=resolve(name,s.getAcademicCourse()); s.setAcademicCourse(c);
        s.setCourse(c==null ? null:c.getName()); s.setDepartment(c==null ? null:c.getDepartment().getName());
    }
    public void assign(Job j, String names) {
        Set<Course> result=new HashSet<>();
        if(names!=null) for(String name:names.split(",")) {
            Course old=j.getAcceptedCourses().stream().filter(c -> c.getName().equalsIgnoreCase(name.trim())).findFirst().orElse(null);
            Course c=resolve(name,old); if(c!=null) result.add(c);
        }
        j.setAcceptedCourses(result);
        j.setEligibleCourses(result.stream().map(Course::getName).sorted().collect(java.util.stream.Collectors.joining(", ")));
    }
    private ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"Registo académico não encontrado."); }
    private ResponseStatusException conflict() { return new ResponseStatusException(HttpStatus.CONFLICT,"O nome ou código já está cadastrado."); }
}
