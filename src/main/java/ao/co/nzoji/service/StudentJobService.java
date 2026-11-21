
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

    private static final ZoneId ZONE =
        ZoneId.of("Africa/Luanda");

    private final InternshipRepository internshipRepository;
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
            JobEligibilityService eligibilityService, InternshipRepository internshipRepository) {
        this.internshipRepository = internshipRepository;

        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.eligibilityService = eligibilityService;
    }

    // =====================================
    // IDENTIFICAR ESTUDANTE AUTENTICADO
    // =====================================

    private Student getApprovedStudent(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "É necessário iniciar sessão."
            );
        }

        User user = userRepository
            .findByEmail(jwt.getSubject())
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
                "A tua conta encontra-se bloqueada."
            );
        }

        // Procurar o Student através do User,
        // sem assumir que possuem o mesmo ID.
        Student student = studentRepository
            .findByUserId(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Completa primeiro o teu perfil."
            ));

        if (student.getStatus() != ProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "O teu perfil precisa de aprovação da Extensão."
            );
        }

        return student;
    }

    // =====================================
    // LISTAR, PESQUISAR E FILTRAR VAGAS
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

        LocalDate today = LocalDate.now(ZONE);

        List<Job> jobs = jobRepository.findAvailableJobs(
            JobStatus.PUBLISHED,
            today,
            ProfileStatus.APPROVED,
            AccountStatus.ACTIVE
        );

        Stream<Job> filtered = jobs.stream();

        // =====================================
        // PESQUISA POR TÍTULO, ÁREA E EMPRESA
        // =====================================

        if (hasText(search)) {

            String term = normalize(search);

            filtered = filtered.filter(job ->
                contains(job.getTitle(), term)
                || contains(job.getArea(), term)
                || contains(
                    job.getCompany().getLegalName(),
                    term
                )
                || contains(
                    job.getCompany().getTradeName(),
                    term
                )
            );
        }

        // =====================================
        // FILTRAR POR PROVÍNCIA
        // =====================================

        if (hasText(province)) {

            String value = normalize(province);

            filtered = filtered.filter(job ->
                normalize(job.getProvince()).equals(value)
            );
        }

        // =====================================
        // FILTRAR POR MODALIDADE
        // =====================================

        if (hasText(workMode)) {

            String value = workMode
                .trim()
                .toUpperCase(Locale.ROOT);

            filtered = filtered.filter(job ->
                value.equals(job.getWorkMode())
            );
        }

        // =====================================
        // FILTRAR POR REMUNERAÇÃO
        // =====================================

        if (paid != null) {

            filtered = filtered.filter(job ->
                paid.equals(job.getPaid())
            );
        }

        // =====================================
        // MOSTRAR APENAS VAGAS ELEGÍVEIS
        // =====================================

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
    // CONSULTAR DETALHES DE UMA VAGA
    // =====================================

    @Transactional(readOnly = true)
    public StudentJobResponse getJobDetails(
            Jwt jwt,
            Long jobId) {

        Student student = getApprovedStudent(jwt);

        Job job = jobRepository
            .findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));

        LocalDate today = LocalDate.now(ZONE);

        // Vaga publicada e dentro do prazo.
        if (job.getStatus() != JobStatus.PUBLISHED
                || job.getApplicationDeadline() == null
                || job.getApplicationDeadline().isBefore(today)) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Esta vaga não está disponível."
            );
        }

        // Empresa aprovada e conta activa.
        Company company = job.getCompany();

        if (company == null
                || company.getStatus() != ProfileStatus.APPROVED
                || company.getUser() == null
                || company.getUser().getAccountStatus()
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

    private String checkEligibility(
            Student student,
            Job job) {

        if (internshipRepository.existsByApplicationStudentIdAndStatusIn(student.getId(), List.of(
            InternshipStatus.PENDING_FORMALIZATION, InternshipStatus.READY_TO_START, InternshipStatus.ACTIVE)))
            return "Já tens um estágio atribuído. Não podes candidatar-te a outra vaga.";
        return eligibilityService.checkEligibility(student, job);
    }

    // =====================================
    // CONVERTER PARA DTO
    // =====================================

   
private StudentJobResponse toResponse(
        Student student,
        Job job) {

    // =====================================
    // EMPRESA
    // =====================================

    Company company = job.getCompany();

    String companyName = hasText(company.getTradeName())
        ? company.getTradeName()
        : company.getLegalName();

    // =====================================
    // LOGÓTIPO DA EMPRESA
    // =====================================

    String companyLogoUrl = null;

    if (hasText(company.getLogoPath())) {
        companyLogoUrl = "/api/companies/"
            + company.getId()
            + "/logo";
    }

    // =====================================
    // ELEGIBILIDADE
    // =====================================

    String eligibilityMessage =
        checkEligibility(student, job);

    Double compatibilityScore =
        eligibilityMessage == null ? eligibilityService.calculateCompatibilityScore(student, job) : null;

    // =====================================
    // VERIFICAR CANDIDATURA
    // =====================================

    boolean alreadyApplied =
        applicationRepository.existsByStudentIdAndJobId(
            student.getId(),
            job.getId()
        );

    // =====================================
    // CONSTRUIR RESPOSTA
    // =====================================

    return new StudentJobResponse(
        job.getId(),

        // EMPRESA
        company.getId(),
        companyName,
        companyLogoUrl,

        // INFORMAÇÕES DA VAGA
        job.getTitle(),
        job.getDescription(),
        job.getResponsibilities(),
        job.getBenefits(),
        job.getArea(),

        // REQUISITOS
        job.getMandatoryRequirements(),
        job.getPreferredRequirements(),
        job.getEligibleCourses(),
        job.getMinimumAcademicYear(),

        // LOCALIZAÇÃO
        job.getProvince(),
        job.getMunicipality(),
        job.getLocation(),
        job.getWorkMode(),
        job.getScheduleType(),

        // CONDIÇÕES
        job.getPositions(),
        job.getDurationMonths(),
        job.getPaid(),
        job.getExpectedStartDate(),
        job.getApplicationDeadline(),

        // ELEGIBILIDADE
        eligibilityMessage == null,

        eligibilityMessage == null
            ? "Cumpre os critérios académicos desta vaga."
            : eligibilityMessage,

        alreadyApplied,
        compatibilityScore,
        eligibilityService.explain(student, job, compatibilityScore)
    );
}


    // =====================================
    // MÉTODOS AUXILIARES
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