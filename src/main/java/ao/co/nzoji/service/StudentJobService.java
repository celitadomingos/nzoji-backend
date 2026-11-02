package ao.co.nzoji.service;

import ao.co.nzoji.dto.response.StudentJobResponse;
import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentJobService {

    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final JobEligibilityService eligibilityService;

    public StudentJobService(
            JobRepository jobRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            ApplicationRepository applicationRepository,
            JobEligibilityService eligibilityService) {

        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.eligibilityService = eligibilityService;
    }

    // =====================================
    // IDENTIFICAR ESTUDANTE
    // =====================================

    private Student getApprovedStudent(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "É necessário iniciar sessão."
            );
        }

        User user = userRepository.findByEmail(jwt.getSubject())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Utilizador não encontrado."
            ));

        if (user.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Acesso exclusivo dos estudantes."
            );
        }

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "A conta encontra-se bloqueada."
            );
        }

        Student student = studentRepository.findById(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Completa primeiro o teu perfil."
            ));

        if (student.getStatus() != ProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "O perfil precisa de aprovação da Extensão."
            );
        }

        return student;
    }

    // =====================================
    // LISTAR E FILTRAR VAGAS
    // =====================================

    @Transactional(readOnly = true)
    public List<StudentJobResponse> getAvailableJobs(
            Jwt jwt,
            String search,
            String province,
            String workMode,
            Boolean paid,
            Boolean eligibleOnly) {

        Student student = getApprovedStudent(jwt);

        LocalDate today = LocalDate.now(
            ZoneId.of("Africa/Luanda")
        );

        List<Job> jobs = jobRepository.findAvailableJobs(
            JobStatus.PUBLISHED,
            today,
            ProfileStatus.APPROVED,
            AccountStatus.ACTIVE
        );

        Stream<Job> filtered = jobs.stream();

        // Pesquisa por título, área e empresa
        if (hasText(search)) {
            String term = normalize(search);

            filtered = filtered.filter(job ->
                contains(job.getTitle(), term)
                || contains(job.getArea(), term)
                || contains(job.getCompany().getLegalName(), term)
                || contains(job.getCompany().getTradeName(), term)
            );
        }

        if (hasText(province)) {
            String value = normalize(province);

            filtered = filtered.filter(job ->
                normalize(job.getProvince()).equals(value)
            );
        }

        if (hasText(workMode)) {
            String value = workMode.trim().toUpperCase(Locale.ROOT);

            filtered = filtered.filter(job ->
                value.equals(job.getWorkMode())
            );
        }

        if (paid != null) {
            filtered = filtered.filter(job ->
                paid.equals(job.getPaid())
            );
        }

        if (Boolean.TRUE.equals(eligibleOnly)) {
            filtered = filtered.filter(job ->
                checkEligibility(student, job) == null
            );
        }

        return filtered
            .map(job -> toResponse(student, job))
            .toList();
    }

    // =====================================
    // CONSULTAR DETALHES DA VAGA
    // =====================================

    @Transactional(readOnly = true)
    public StudentJobResponse getJobDetails(
            Jwt jwt,
            Long jobId) {

        Student student = getApprovedStudent(jwt);

        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));

        LocalDate today = LocalDate.now(
            ZoneId.of("Africa/Luanda")
        );

        if (job.getStatus() != JobStatus.PUBLISHED
                || job.getApplicationDeadline() == null
                || job.getApplicationDeadline().isBefore(today)
                || job.getCompany().getStatus()
                    != ProfileStatus.APPROVED
                || job.getCompany().getUser().getAccountStatus()
                    != AccountStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Esta vaga não está disponível."
            );
        }

        return toResponse(student, job);
    }

    // =====================================
    // VERIFICAR ELEGIBILIDADE ACADÉMICA
    // =====================================

    private String checkEligibility(Student student, Job job) {
        return eligibilityService.checkEligibility(student, job);
    }

    // =====================================
    // CONVERTER PARA DTO
    // =====================================

    private StudentJobResponse toResponse(
            Student student,
            Job job) {

        Company company = job.getCompany();

        String companyName = hasText(company.getTradeName())
            ? company.getTradeName()
            : company.getLegalName();

        String eligibilityMessage =
            checkEligibility(student, job);

        boolean alreadyApplied =
            applicationRepository.existsByStudentIdAndJobId(
                student.getId(),
                job.getId()
            );

        return new StudentJobResponse(
            job.getId(),

            company.getId(),
            companyName,

            job.getTitle(),
            job.getDescription(),
            job.getResponsibilities(),
            job.getBenefits(),
            job.getArea(),

            job.getMandatoryRequirements(),
            job.getPreferredRequirements(),
            job.getEligibleCourses(),
            job.getMinimumAcademicYear(),

            job.getProvince(),
            job.getMunicipality(),
            job.getLocation(),
            job.getWorkMode(),
            job.getScheduleType(),

            job.getPositions(),
            job.getDurationMonths(),
            job.getPaid(),
            job.getExpectedStartDate(),
            job.getApplicationDeadline(),

            eligibilityMessage == null,
            eligibilityMessage == null
                ? "Cumpre os critérios académicos desta vaga."
                : eligibilityMessage,
            alreadyApplied
        );
    }

    // =====================================
    // AUXILIARES
    // =====================================

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean contains(
            String value,
            String normalizedTerm) {

        return normalize(value).contains(normalizedTerm);
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        String normalized = Normalizer.normalize(
            value,
            Normalizer.Form.NFD
        );

        return normalized
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .trim();
    }
}
