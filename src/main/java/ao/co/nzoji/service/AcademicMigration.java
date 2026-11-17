package ao.co.nzoji.service;
import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
public class AcademicMigration implements ApplicationRunner {
    private final StudentRepository students; private final JobRepository jobs;
    private final CourseRepository courses; private final DepartmentRepository departments;
    public AcademicMigration(StudentRepository students,JobRepository jobs,CourseRepository courses,DepartmentRepository departments) {
        this.students=students;this.jobs=jobs;this.courses=courses;this.departments=departments;
    }
    @Override @Transactional
    public void run(ApplicationArguments args) {
        for(Student s:students.findAll()) if(s.getAcademicCourse()==null && text(s.getCourse())) s.setAcademicCourse(course(s.getCourse(),s.getDepartment()));
        for(Job j:jobs.findAll()) if(j.getAcceptedCourses().isEmpty() && text(j.getEligibleCourses()))
            for(String name:j.getEligibleCourses().split(",")) if(text(name)) j.getAcceptedCourses().add(course(name,null));
    }
    private Course course(String name,String department) {
        return courses.findByNameIgnoreCase(name.trim()).orElseGet(() -> {
            String dn=text(department) ? department.trim():"Por classificar";
            Department d=departments.findByNameIgnoreCase(dn).orElseGet(() -> {
                Department created=new Department(); created.setName(dn); created.setCode(code("D",dn)); return departments.save(created);
            });
            Course c=new Course();c.setName(name.trim());c.setCode(code("C",name.trim()));c.setDepartment(d);return courses.save(c);
        });
    }
    private String code(String prefix,String name) { return prefix+"-"+java.util.UUID.nameUUIDFromBytes(name.toLowerCase(java.util.Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private boolean text(String s) { return s!=null && !s.isBlank(); }
}
