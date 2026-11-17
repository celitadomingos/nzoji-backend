package ao.co.nzoji.service;
import ao.co.nzoji.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class JobEligibilityServiceTest {
    private final JobEligibilityService service=new JobEligibilityService();
    Student student() { Student s=new Student();s.setCourse("Engenharia Informática");s.setAcademicYear(5);s.setSkills("Java, SQL, Angular, Git, Spring Boot");s.setAreasOfInterest("Desenvolvimento de Software");return s; }
    Job job() { Job j=new Job();j.setEligibleCourses("Engenharia Informática");j.setMinimumAcademicYear(3);j.setMandatoryRequirements("Java, SQL");j.setPreferredRequirements("Angular, Git, Docker, Spring Boot");j.setArea("Desenvolvimento de Software");return j; }
    @Test void exampleProduces82point5() { assertEquals(82.5,service.calculateCompatibilityScore(student(),job())); }
    @Test void missingMandatorySkillEliminatesDespitePreferences() { Student s=student();s.setSkills("Angular, Git, Docker, Spring Boot");assertNotNull(service.checkEligibility(s,job()));assertNull(service.calculateCompatibilityScore(s,job())); }
    @Test void mandatorySkillsNeverContributeToScore() { Job j=job();j.setPreferredRequirements(null);assertEquals(30.0,service.calculateCompatibilityScore(student(),j)); }
    @Test void missingInterestIsZeroWithoutRedistributingWeights() {Student s=student();s.setAreasOfInterest(null);assertEquals(52.5,service.calculateCompatibilityScore(s,job()));}
    @Test void noCriteriaIsZero() {Job j=job();j.setPreferredRequirements(null);j.setArea(null);assertEquals(0.0,service.calculateCompatibilityScore(student(),j));}
    @Test void completeLabelsPreserveTechnicalSkills() {Student s=student();s.setSkills("C++, C#, Git, Spring Boot");Job j=job();j.setMandatoryRequirements("C++, C#, Git, Spring Boot");assertNull(service.checkEligibility(s,j));s.setSkills("C, Spring");assertNotNull(service.checkEligibility(s,j));}
    @Test void courseAndYearAreEliminatory() {Student s=student();s.setCourse("Gestão");assertNull(service.calculateCompatibilityScore(s,job()));s.setCourse("Engenharia Informática");s.setAcademicYear(2);assertNull(service.calculateCompatibilityScore(s,job()));}
    @Test void unrelatedDescriptionDoesNotAffectScore() {Job j=job();j.setDescription("Vendas e marketing");j.setTitle("Outra descrição");assertEquals(82.5,service.calculateCompatibilityScore(student(),j));}
    @Test void caseAndAccentsAreNormalized() {Student s=student();s.setAreasOfInterest("desenvolvimento DE software");s.setSkills("JAVA; SQL; ANGULAR; GIT; SPRING BOOT");assertEquals(82.5,service.calculateCompatibilityScore(s,job()));}
}
