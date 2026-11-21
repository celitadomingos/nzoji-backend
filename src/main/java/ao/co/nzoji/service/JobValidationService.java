package ao.co.nzoji.service;

import ao.co.nzoji.dto.response.JobResponse;
import ao.co.nzoji.dto.response.JobValidationHistoryResponse;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JobValidationService {

    private final JobRepository jobRepository;
    private final JobValidationHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public JobValidationService(
            JobRepository jobRepository,
            JobValidationHistoryRepository historyRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.jobRepository = jobRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =====================================
    // IDENTIFICAR UTILIZADOR DA EXTENSÃO
    // =====================================

    private User getExtension(Jwt jwt) {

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

        if (user.getRole() != Role.EXTENSION) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Acesso exclusivo da Extensão."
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
    // LISTAR VAGAS
    // =====================================

    @Transactional(readOnly = true)
    public List<JobResponse> getJobs(
            Jwt jwt,
            JobStatus status) {

        getExtension(jwt);

        List<Job> jobs = status == null
            ? jobRepository.findAll()
            : jobRepository.findByStatusOrderByCreatedAtDesc(status);

        return jobs.stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR VAGA
    // =====================================

    @Transactional(readOnly = true)
    public JobResponse getJob(Jwt jwt, Long jobId) {

        getExtension(jwt);

        return toResponse(findJob(jobId));
    }

    // =====================================
    // APROVAR E PUBLICAR
    // =====================================

    @Transactional
    public JobResponse approveJob(Jwt jwt, Long jobId) {

        User extension = getExtension(jwt);
        Job job = findJob(jobId);

        requirePending(job);

        // Evitar publicar vagas com prazo expirado
        if (job.getApplicationDeadline() == null
                || job.getApplicationDeadline()
                    .isBefore(LocalDate.now())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "O prazo de candidatura expirou. "
                    + "Solicita a actualização da vaga."
            );
        }

        JobStatus previousStatus = job.getStatus();

        job.setStatus(JobStatus.PUBLISHED);
        job.setRejectionReason(null);
        job.setReviewedAt(LocalDateTime.now());
        job.setPublishedAt(LocalDateTime.now());
        job.setReviewedBy(extension);

        Job saved = jobRepository.saveAndFlush(job);

        saveHistory(
            saved,
            previousStatus,
            JobStatus.PUBLISHED,
            null,
            extension
        );

        notificationService.create(
            saved.getCompany().getUser(),
            NotificationType.JOB_APPROVED,
            "Vaga aprovada",
            "A vaga \"" + saved.getTitle()
                + "\" foi aprovada e publicada.",
            "/company/jobs/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // REJEITAR VAGA
    // =====================================

    @Transactional
    public JobResponse rejectJob(
            Jwt jwt,
            Long jobId,
            String reason) {

        User extension = getExtension(jwt);
        Job job = findJob(jobId);

        requirePending(job);
        String validatedReason = requireReason(reason);

        JobStatus previousStatus = job.getStatus();

        job.setStatus(JobStatus.REJECTED);
        job.setRejectionReason(validatedReason);
        job.setReviewedAt(LocalDateTime.now());
        job.setReviewedBy(extension);

        Job saved = jobRepository.saveAndFlush(job);

        saveHistory(
            saved,
            previousStatus,
            JobStatus.REJECTED,
            validatedReason,
            extension
        );

        notificationService.create(
            saved.getCompany().getUser(),
            NotificationType.JOB_REJECTED,
            "Vaga rejeitada",
            "A vaga \"" + saved.getTitle()
                + "\" foi rejeitada. Motivo: "
                + validatedReason,
            "/company/jobs/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // SOLICITAR CORRECÇÕES
    // =====================================

    @Transactional
    public JobResponse requestCorrections(
            Jwt jwt,
            Long jobId,
            String reason) {

        User extension = getExtension(jwt);
        Job job = findJob(jobId);

        requirePending(job);
        String validatedReason = requireReason(reason);

        JobStatus previousStatus = job.getStatus();

        job.setStatus(JobStatus.CORRECTION_REQUIRED);
        job.setRejectionReason(validatedReason);
        job.setReviewedAt(LocalDateTime.now());
        job.setReviewedBy(extension);

        Job saved = jobRepository.saveAndFlush(job);

        saveHistory(
            saved,
            previousStatus,
            JobStatus.CORRECTION_REQUIRED,
            validatedReason,
            extension
        );

        notificationService.create(
            saved.getCompany().getUser(),
            NotificationType.JOB_REJECTED,
            "Correcções necessárias na vaga",
            "A vaga \"" + saved.getTitle()
                + "\" precisa de correcções. Motivo: "
                + validatedReason,
            "/company/jobs/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // HISTÓRICO DA VAGA
    // =====================================

    @Transactional(readOnly = true)
    public List<JobValidationHistoryResponse> getHistory(
            Jwt jwt,
            Long jobId) {

        getExtension(jwt);
        findJob(jobId);

        return historyRepository
            .findByJobIdOrderByCreatedAtDescIdDesc(jobId)
            .stream()
            .map(history -> {

                User reviewer = history.getReviewedBy();

                return new JobValidationHistoryResponse(
                    history.getId(),
                    history.getJob().getId(),
                    history.getPreviousStatus(),
                    history.getNewStatus(),
                    history.getReason(),
                    reviewer != null ? reviewer.getId() : null,
                    reviewer != null ? reviewer.getName() : null,
                    history.getCreatedAt()
                );
            })
            .toList();
    }

    // =====================================
    // MÉTODOS AUXILIARES
    // =====================================

    private Job findJob(Long jobId) {

        return jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));
    }

    private void requirePending(Job job) {

        if (job.getStatus() != JobStatus.PENDING_REVIEW) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A vaga não está pendente de aprovação."
            );
        }
    }

    private String requireReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "É obrigatório indicar o motivo da decisão."
            );
        }

        String value = reason.trim();

        if (value.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O motivo não pode ultrapassar 1000 caracteres."
            );
        }

        return value;
    }

    private void saveHistory(
            Job job,
            JobStatus previousStatus,
            JobStatus newStatus,
            String reason,
            User reviewer) {

        JobValidationHistory history =
            new JobValidationHistory();

        history.setJob(job);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setReason(reason);
        history.setReviewedBy(reviewer);

        historyRepository.save(history);
    }

    private JobResponse toResponse(Job job) {

        Company company = job.getCompany();

        String companyName = company.getTradeName();

        if (companyName == null || companyName.isBlank()) {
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
}
