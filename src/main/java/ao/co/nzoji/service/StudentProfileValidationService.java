package ao.co.nzoji.service;

import ao.co.nzoji.model.Student;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class StudentProfileValidationService {

    public List<String> getMissingFields(
            Student student) {

        List<String> missing = new ArrayList<>();

        if (isBlank(student.getProfileImagePath()))
            missing.add("Fotografia de perfil");

        if (isBlank(student.getPhone()))
            missing.add("Número de telefone");

        if (isBlank(student.getStudentNumber()))
            missing.add("Número de estudante");

        if (isBlank(student.getCourse()))
            missing.add("Curso");

        if (isBlank(student.getDepartment()))
            missing.add("Departamento");

        if (student.getAcademicYear() == null
                || student.getAcademicYear() < 1)
            missing.add("Ano académico válido");

        if (isBlank(student.getAcademicPeriod()))
            missing.add("Ano lectivo");

        if (isBlank(student.getAvailability()))
            missing.add("Disponibilidade");

        if (isBlank(student.getCvPath()))
            missing.add("Curriculum Vitae");

        if (isBlank(student.getEnrollmentProofPath()))
            missing.add("Comprovativo académico");

        return missing;
    }

    public boolean isComplete(Student student) {
        return getMissingFields(student).isEmpty();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
