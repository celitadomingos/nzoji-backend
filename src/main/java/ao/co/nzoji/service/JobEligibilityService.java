package ao.co.nzoji.service;

import ao.co.nzoji.model.Job;
import ao.co.nzoji.model.Student;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class JobEligibilityService {

    private static final Pattern WORD_PATTERN =
        Pattern.compile("[\\p{L}\\p{N}+#]+");

    private static final Set<String> STOP_WORDS = Set.of(
        "a", "ao", "aos", "as", "com", "da", "das", "de", "do",
        "dos", "e", "em", "na", "nas", "no", "nos", "o", "os",
        "ou", "para", "por", "que", "se", "um", "uma", "uns", "umas",
        "estagio", "oportunidade", "vaga"
    );

    public String checkEligibility(Student student, Job job) {

        // =====================================
        // VERIFICAR CURSO
        // =====================================

        if (!job.getAcceptedCourses().isEmpty()) {
            if (student.getAcademicCourse()==null || job.getAcceptedCourses().stream().noneMatch(c -> c.getId().equals(student.getAcademicCourse().getId())))
                return "O teu curso não está entre os cursos elegíveis para esta vaga.";
        } else if (hasText(job.getEligibleCourses())) {
            boolean accepted=Arrays.stream(job.getEligibleCourses().split(",")).map(this::normalize).anyMatch(c -> c.equals(normalize(student.getCourse())));
            if(!accepted) return "O teu curso não está entre os cursos elegíveis para esta vaga.";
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

        Set<String> missing = new java.util.TreeSet<>(terms(job.getMandatoryRequirements()));
        missing.removeAll(terms(student.getSkills()));
        if (!missing.isEmpty()) return "Faltam competências obrigatórias: " + String.join(", ", missing) + ".";
        return null;
    }

    public boolean isEligible(Student student, Job job) {
        return checkEligibility(student, job) == null;
    }

    public Double calculateCompatibilityScore(Student student, Job job) {
        if (!isEligible(student,job)) return null;
        Set<String> preferred=terms(job.getPreferredRequirements());
        Set<String> interests=terms(job.getArea());
        double cp=preferred.isEmpty() ? 0:matchRatio(terms(student.getSkills()),preferred);
        double ip=interests.isEmpty() ? 0:matchRatio(terms(student.getAreasOfInterest()),interests);
        // Missing criteria contribute zero; weights remain 70/30.
        return Math.round(1000 * (0.70*cp + 0.30*ip))/10.0;
    }

    public String explain(Student student,Job job,Double score) {
        if(score==null) return null;
        Set<String> preferred=terms(job.getPreferredRequirements());
        Set<String> matched=new HashSet<>(preferred); matched.retainAll(terms(student.getSkills()));
        Set<String> areas=terms(job.getArea());
        Set<String> interests=new HashSet<>(areas); interests.retainAll(terms(student.getAreasOfInterest()));
        return "Competências preferenciais: "+matched.size()+" de "+preferred.size()+" (70%). Interesses: "+interests.size()+" de "+areas.size()+" (30%). Critérios não definidos contribuem 0. Competências obrigatórias são eliminatórias.";
    }

    public String getRecommendationReason(Double score) {
        if (score == null) {
            return null;
        }
        if (score >= 70) {
            return "Compatibilidade elevada com as competências e interesses do estudante.";
        }
        if (score >= 40) {
            return "Compatibilidade parcial com as competências e interesses do estudante.";
        }
        if (score > 0) {
            return "Foram encontradas algumas correspondências com o teu perfil.";
        }
        return "Ainda não foram identificadas competências ou interesses correspondentes.";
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

    private double matchRatio(Set<String> profileTerms, Set<String> opportunityTerms) {
        if (profileTerms.isEmpty()) {
            return 0;
        }

        Set<String> matches = new HashSet<>(profileTerms);
        matches.retainAll(opportunityTerms);
        return (double) matches.size() / opportunityTerms.size();
    }

    private Set<String> terms(String... values) {
        Set<String> result=new HashSet<>();
        for(String value:values) if(value!=null) {
            for(String label:normalize(value).split("[,;\\n\\r]+|\\s+e\\s+")) {
                String term=label.trim().replaceAll("\\s+", " ");
                if(!term.isEmpty()) result.add(term);
            }
        }
        return result;
    }
}
