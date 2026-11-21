
package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.CreateJobRequest;
import ao.co.nzoji.dto.request.UpdateJobRequest;
import ao.co.nzoji.dto.response.JobResponse;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Company;
import ao.co.nzoji.model.Job;
import ao.co.nzoji.model.JobStatus;
import ao.co.nzoji.model.JobValidationHistory;
import ao.co.nzoji.model.NotificationType;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;

import ao.co.nzoji.repository.CompanyRepository;
import ao.co.nzoji.repository.JobRepository;
import ao.co.nzoji.repository.JobValidationHistoryRepository;
import ao.co.nzoji.repository.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JobService {
    private final AcademicService academicService;

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final JobValidationHistoryRepository historyRepository;

    public JobService(
            JobRepository jobRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            JobValidationHistoryRepository historyRepository, AcademicService academicService) {

        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.academicService = academicService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.historyRepository = historyRepository;
    }

    // =====================================
    // IDENTIFICAR EMPRESA AUTENTICADA
    // =====================================

    private User getAuthenticatedCompany(Jwt jwt) {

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

        if (user.getRole() != Role.COMPANY) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Acesso exclusivo das empresas."
            );
        }

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "A conta encontra-se bloqueada."
            );
        }

        return user;
    }

    // =====================================
    // VERIFICAR PERFIL APROVADO
    // =====================================

    private Company getApprovedCompany(User user) {

        Company company = companyRepository.findById(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "É necessário completar o perfil da empresa."
            ));

        if (company.getStatus() != ProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "O perfil da empresa precisa de aprovação "
                    + "da Extensão antes de gerir vagas."
            );
        }

        return company;
    }

    // =====================================
    // CRIAR VAGA
    // =====================================

    @Transactional
    public JobResponse createJob(
            Jwt jwt,
            CreateJobRequest request) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getApprovedCompany(user);

        validateDates(
            request.expectedStartDate(),
            request.applicationDeadline()
        );

        Job job = new Job();

        job.setCompany(company);
        job.setStatus(JobStatus.DRAFT);

        job.setTitle(clean(request.title()));
        job.setDescription(clean(request.description()));
        job.setResponsibilities(clean(request.responsibilities()));
        job.setBenefits(clean(request.benefits()));
        job.setArea(clean(request.area()));

        job.setMandatoryRequirements(
            clean(request.mandatoryRequirements())
        );
        job.setPreferredRequirements(
            clean(request.preferredRequirements())
        );
        academicService.assign(job, request.eligibleCourses());
        job.setMinimumAcademicYear(
            request.minimumAcademicYear()
        );

        job.setProvince(clean(request.province()));
        job.setMunicipality(clean(request.municipality()));
        job.setLocation(clean(request.location()));

        job.setWorkMode(request.workMode());
        job.setScheduleType(request.scheduleType());

        job.setPositions(request.positions());
        job.setDurationMonths(request.durationMonths());
        job.setPaid(request.paid());

        job.setExpectedStartDate(request.expectedStartDate());
        job.setApplicationDeadline(request.applicationDeadline());

        return toResponse(jobRepository.save(job));
    }

    // =====================================
    // LISTAR VAGAS DA EMPRESA
    // =====================================

    @Transactional(readOnly = true)
    public List<JobResponse> getMyJobs(Jwt jwt) {

        User user = getAuthenticatedCompany(jwt);

        return jobRepository
            .findByCompanyIdOrderByCreatedAtDesc(user.getId())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR VAGA DA EMPRESA
    // =====================================

    @Transactional(readOnly = true)
    public JobResponse getMyJob(Jwt jwt, Long jobId) {

        User user = getAuthenticatedCompany(jwt);

        Job job = findOwnedJob(user.getId(), jobId);

        return toResponse(job);
    }

    // =====================================
    // ACTUALIZAR VAGA
    // =====================================

    @Transactional
    public JobResponse updateJob(
            Jwt jwt,
            Long jobId,
            UpdateJobRequest request) {

        User user = getAuthenticatedCompany(jwt);
        getApprovedCompany(user);

        Job job = findOwnedJob(user.getId(), jobId);

        requireEditable(job);

        // null significa: manter o valor actual

        if (request.title() != null) {
            job.setTitle(clean(request.title()));
        }

        if (request.description() != null) {
            job.setDescription(clean(request.description()));
        }

        if (request.responsibilities() != null) {
            job.setResponsibilities(
                clean(request.responsibilities())
            );
        }

        if (request.benefits() != null) {
            job.setBenefits(clean(request.benefits()));
        }

        if (request.area() != null) {
            job.setArea(clean(request.area()));
        }

        if (request.mandatoryRequirements() != null) {
            job.setMandatoryRequirements(
                clean(request.mandatoryRequirements())
            );
        }

        if (request.preferredRequirements() != null) {
            job.setPreferredRequirements(
                clean(request.preferredRequirements())
            );
        }

        if (request.eligibleCourses() != null) {
            academicService.assign(job, request.eligibleCourses());
        }

        if (request.minimumAcademicYear() != null) {
            job.setMinimumAcademicYear(
                request.minimumAcademicYear()
            );
        }

        if (request.province() != null) {
            job.setProvince(clean(request.province()));
        }

        if (request.municipality() != null) {
            job.setMunicipality(clean(request.municipality()));
        }

        if (request.location() != null) {
            job.setLocation(clean(request.location()));
        }

        if (request.workMode() != null) {
            job.setWorkMode(request.workMode());
        }

        if (request.scheduleType() != null) {
            job.setScheduleType(request.scheduleType());
        }

        if (request.positions() != null) {
            job.setPositions(request.positions());
        }

        if (request.durationMonths() != null) {
            job.setDurationMonths(request.durationMonths());
        }

        if (request.paid() != null) {
            job.setPaid(request.paid());
        }

        if (request.expectedStartDate() != null) {
            job.setExpectedStartDate(
                request.expectedStartDate()
            );
        }

        if (request.applicationDeadline() != null) {
            job.setApplicationDeadline(
                request.applicationDeadline()
            );
        }

        validateDates(
            job.getExpectedStartDate(),
            job.getApplicationDeadline()
        );

        // Mantemos CORRECTION_REQUIRED até à nova submissão.
        // Assim, a empresa continua a ver que a vaga
        // ainda precisa de ser reenviada à Extensão.

        return toResponse(jobRepository.save(job));
    }

    // =====================================
    // SUBMETER VAGA À EXTENSÃO
    // =====================================

    
    @Transactional
    public JobResponse submitJob(Jwt jwt, Long jobId) {

        User user = getAuthenticatedCompany(jwt);
        getApprovedCompany(user);

        Job job = findOwnedJob(user.getId(), jobId);

        requireEditable(job);
        validateForSubmission(job);

        JobStatus previousStatus = job.getStatus();

        job.setStatus(JobStatus.PENDING_REVIEW);
        job.setSubmittedAt(LocalDateTime.now());

        job.setRejectionReason(null);
        job.setReviewedAt(null);
        job.setReviewedBy(null);

        Job saved = jobRepository.saveAndFlush(job);

        // Histórico da submissão
        JobValidationHistory history =
            new JobValidationHistory();

        history.setJob(saved);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(JobStatus.PENDING_REVIEW);
        history.setReviewedBy(null);
        history.setReason(null);

        historyRepository.save(history);

        // Notificação para a Extensão
        notificationService.notifyRole(
            Role.EXTENSION,
            NotificationType.JOB_SUBMITTED,
            "Nova vaga para validação",
            "A empresa " + user.getName()
                + " submeteu a vaga \""
                + saved.getTitle()
                + "\" para aprovação.",
            "/extension/jobs/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // LOCALIZAR VAGA DA EMPRESA
    // =====================================

    private Job findOwnedJob(
            Long companyId,
            Long jobId) {

        return jobRepository
            .findByIdAndCompanyId(jobId, companyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));
    }

    // =====================================
    // VERIFICAR SE A VAGA PODE SER EDITADA
    // =====================================

    private void requireEditable(Job job) {

        if (job.getStatus() != JobStatus.DRAFT
                && job.getStatus()
                    != JobStatus.CORRECTION_REQUIRED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A vaga não pode ser alterada no estado "
                    + job.getStatus() + "."
            );
        }
    }

    // =====================================
    // VALIDAR CAMPOS ANTES DA SUBMISSÃO
    // =====================================

    private void validateForSubmission(Job job) {

        if (isBlank(job.getTitle())
                || isBlank(job.getDescription())
                || isBlank(job.getResponsibilities())
                || isBlank(job.getArea())
                || isBlank(job.getMandatoryRequirements())
                || isBlank(job.getEligibleCourses())
                || isBlank(job.getProvince())
                || isBlank(job.getMunicipality())
                || isBlank(job.getWorkMode())
                || isBlank(job.getScheduleType())
                || job.getMinimumAcademicYear() == null
                || job.getPositions() == null
                || job.getDurationMonths() == null
                || job.getPaid() == null
                || job.getApplicationDeadline() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A vaga tem campos obrigatórios por preencher."
            );
        }

        if (job.getMinimumAcademicYear() < 1
                || job.getMinimumAcademicYear() > 7
                || job.getPositions() < 1
                || job.getDurationMonths() < 1) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ano académico, posições ou duração inválidos."
            );
        }

        if (!List.of(
                "PRESENTIAL", "REMOTE", "HYBRID"
            ).contains(job.getWorkMode())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Modalidade inválida."
            );
        }

        if (!List.of(
                "FULL_TIME", "PART_TIME"
            ).contains(job.getScheduleType())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tipo de horário inválido."
            );
        }

        validateDates(
            job.getExpectedStartDate(),
            job.getApplicationDeadline()
        );
    }

    // =====================================
    // VALIDAR DATAS
    // =====================================

    private void validateDates(
            LocalDate expectedStartDate,
            LocalDate applicationDeadline) {

        if (applicationDeadline != null
                && applicationDeadline.isBefore(LocalDate.now())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data limite não pode estar no passado."
            );
        }

        if (expectedStartDate != null
                && applicationDeadline != null
                && expectedStartDate.isBefore(applicationDeadline)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data prevista de início não pode ser "
                    + "anterior ao fim das candidaturas."
            );
        }
    }

    // =====================================
    // CONVERTER JOB PARA RESPONSE
    // =====================================

    private JobResponse toResponse(Job job) {

        Company company = job.getCompany();

        String companyName = company.getTradeName();

        if (isBlank(companyName)) {
            companyName = company.getLegalName();
        }

        return new JobResponse(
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

            job.getStatus(),
            job.getRejectionReason(),
            job.getSubmittedAt(),
            job.getReviewedAt(),
            job.getPublishedAt(),

            job.getCreatedAt(),
            job.getUpdatedAt()
        );
    }

    private String clean(String value) {
        return value == null ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
