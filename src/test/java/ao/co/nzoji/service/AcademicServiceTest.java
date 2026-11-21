package ao.co.nzoji.service;
import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AcademicServiceTest {
    final CourseRepository courses=mock(CourseRepository.class);
    final DepartmentRepository departments=mock(DepartmentRepository.class);
    final AcademicService service=new AcademicService(courses,departments);
    Course course(boolean active) {
        Department d=mock(Department.class);when(d.isActive()).thenReturn(true);when(d.getName()).thenReturn("Tecnologias");
        Course c=mock(Course.class);when(c.getId()).thenReturn(1L);when(c.isActive()).thenReturn(active);when(c.getDepartment()).thenReturn(d);when(c.getName()).thenReturn("Informática");
        when(courses.findByNameIgnoreCase("Informática")).thenReturn(Optional.of(c));return c;
    }
    @Test void rejectsNewSelectionOfInactiveCourse() {course(false);assertThrows(ResponseStatusException.class,()->service.resolve("Informática",null));}
    @Test void preservesExistingInactiveCourse() {Course c=course(false);assertSame(c,service.resolve("Informática",c));}
    @Test void derivesDepartmentFromCatalog() {Course c=course(true);Student s=new Student();service.assign(s,"Informática");assertSame(c,s.getAcademicCourse());assertEquals("Tecnologias",s.getDepartment());}
    @Test void rejectsUnknownCourse() {assertThrows(ResponseStatusException.class,()->service.resolve("Inexistente",null));}
    @Test void blocksDuplicateCode() {when(courses.existsByCodeIgnoreCaseAndIdNot("INF",-1L)).thenReturn(true);assertThrows(ResponseStatusException.class,()->service.saveCourse(null,new AcademicService.Input("Informática","INF",true,1L)));}
    @Test void comparesCourseIdsEvenAfterRenaming() {
        Course c=course(true);Course other=mock(Course.class);when(other.getId()).thenReturn(1L);
        Student s=new Student();s.setAcademicCourse(c);Job j=new Job();j.getAcceptedCourses().add(other);
        assertNull(new JobEligibilityService().checkEligibility(s,j));
        when(other.getId()).thenReturn(2L);assertNotNull(new JobEligibilityService().checkEligibility(s,j));
    }
}
