package ao.co.nzoji.service;

import ao.co.nzoji.model.Job;
import ao.co.nzoji.model.Student;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class JobEligibilityService {

    public String checkEligibility(Student student, Job job) {

        // =====================================
        // VERIFICAR CURSO
        // =====================================

        if (hasText(job.getEligibleCourses())) {

            String studentCourse = normalize(student.getCourse());

            boolean accepted = Arrays.stream(
                job.getEligibleCourses().split(",")
            ).map(this::normalize)
             .anyMatch(course ->
                 !course.isEmpty()
                 && course.equals(studentCourse)
             );

            if (!accepted) {
                return "O teu curso não está entre os cursos "
                    + "elegíveis para esta vaga.";
            }
        }

        // =====================================
        // VERIFICAR ANO ACADÉMICO
        // =====================================

        if (job.getMinimumAcademicYear() != null) {

            Integer studentYear =
                parseYear(student.getAcademicYear());

            if (studentYear == null) {
                return "Actualiza o ano académico no teu perfil.";
            }

            if (studentYear < job.getMinimumAcademicYear()) {
                return "Esta vaga exige estudantes a partir "
                    + "do " + job.getMinimumAcademicYear()
                    + ".º ano académico.";
            }
        }

        return null;
    }

    public boolean isEligible(Student student, Job job) {
        return checkEligibility(student, job) == null;
    }

    private Integer parseYear(Object value) {

        if (value == null) {
            return null;
        }

        String text = value.toString().trim();

        Matcher matcher = Pattern.compile("^(\\d+)")
            .matcher(text);

        if (!matcher.find()) {
            return null;
        }

        try {
            return Integer.valueOf(matcher.group(1));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return Normalizer.normalize(
            value,
            Normalizer.Form.NFD
        )
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT)
        .trim();
    }
}
