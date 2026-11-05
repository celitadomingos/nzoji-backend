
package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.UpdateApplicationStatusRequest;
import ao.co.nzoji.dto.response.ApplicationResponse;
import ao.co.nzoji.dto.response.ApplicationStatusHistoryResponse;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CompanyApplicationService {

    private static final ZoneId ZONE =
        ZoneId.of("Africa/Luanda");

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final JobRepository jobRepository;
    private final StudentRepository studentRepository;
    private final InternshipRepository internshipRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public CompanyApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            JobRepository jobRepository,
            StudentRepository studentRepository,
            InternshipRepository internshipRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.internshipRepository = internshipRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =====================================
    // IDENTIFICAR EMPRESA AUTENTICADA
    // =====================================

    private User getCompanyUser(Jwt jwt) {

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
    // VALIDAR EMPRESA APROVADA
    // =====================================

    private void requireApprovedCompany(User user) {

        Company company = companyRepository
            .findById(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Perfil da empresa não encontrado."
            ));

        if (company.getStatus() != ProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "A empresa precisa de aprovação da Extensão."
            );
        }
    }

    // =====================================
    // LISTAR CANDIDATURAS RECEBIDAS
    // =====================================

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplications(Jwt jwt) {

        User user = getCompanyUser(jwt);

        return applicationRepository
            .findByJobCompanyIdOrderBySubmittedAtDesc(
                user.getId()
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // LISTAR CANDIDATURAS DE UMA VAGA
    // =====================================

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getJobApplications(
            Jwt jwt,
            Long jobId) {

        User user = getCompanyUser(jwt);

        jobRepository
            .findByIdAndCompanyId(jobId, user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));

        return applicationRepository
            .findByJobIdOrderBySubmittedAtDesc(jobId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR CANDIDATURA
    // =====================================

    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(
            Jwt jwt,
            Long applicationId) {

        User user = getCompanyUser(jwt);

        Application application = findOwnedApplication(
            user.getId(),
            applicationId
        );

        return toResponse(application);
    }

    // =====================================
    // ACTUALIZAR ESTADO DA CANDIDATURA
    // =====================================

    @Transactional
    public ApplicationResponse updateStatus(
            Jwt jwt,
            Long applicationId,
            UpdateApplicationStatusRequest request) {

        User user = getCompanyUser(jwt);

        requireApprovedCompany(user);

        if (request == null || request.status() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Indica o novo estado da candidatura."
            );
        }

        Application application = findOwnedApplication(
            user.getId(),
            applicationId
        );

        ApplicationStatus previousStatus =
            application.getStatus();

        ApplicationStatus newStatus =
            request.status();

        // =====================================
        // VALIDAR TRANSIÇÃO
        // =====================================

        validateTransition(previousStatus, newStatus);

        // =====================================
        // VALIDAR ACEITAÇÃO DO ESTUDANTE
        // =====================================

        if (newStatus == ApplicationStatus.ACCEPTED) {

            Long studentId =
                application.getStudent().getId();

            // Bloquear o estudante para impedir
            // aceitações simultâneas por empresas
            // diferentes.
            studentRepository
                .findByIdForUpdate(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Estudante não encontrado."
                ));

            // Verificar se já existe uma candidatura aceite.
            if (applicationRepository
                    .existsByStudentIdAndStatus(
                        studentId,
                        ApplicationStatus.ACCEPTED
                    )) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este estudante já possui outra "
                        + "candidatura aceite."
                );
            }

            // Verificar estágios pendentes,
            // formalizados ou em curso.
            boolean hasOngoingInternship = internshipRepository
                .existsByApplicationStudentIdAndStatusIn(
                    studentId,
                    List.of(
                        InternshipStatus.PENDING_FORMALIZATION,
                        InternshipStatus.READY_TO_START,
                        InternshipStatus.ACTIVE
                    )
                );

            if (hasOngoingInternship) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este estudante já possui um estágio "
                        + "pendente de formalização, "
                        + "formalizado ou em curso."
                );
            }

            // Bloquear a vaga para garantir
            // o limite de posições disponíveis.
            Job lockedJob = jobRepository
                .findByIdForUpdate(
                    application.getJob().getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Vaga não encontrada."
                ));

            // Verificar número de candidatos aceites.
            long accepted = applicationRepository
                .countByJobIdAndStatus(
                    lockedJob.getId(),
                    ApplicationStatus.ACCEPTED
                );

            if (lockedJob.getPositions() == null
                    || lockedJob.getPositions() <= 0
                    || accepted >= lockedJob.getPositions()) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A vaga já atingiu o limite "
                        + "de candidatos aceites."
                );
            }
        }

        // =====================================
        // AGENDAMENTO DE ENTREVISTA
        // =====================================

        if (newStatus == ApplicationStatus.INTERVIEW_SCHEDULED) {

            if (request.interviewScheduledAt() == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Indica a data e a hora da entrevista."
                );
            }

            LocalDateTime now =
                LocalDateTime.now(ZONE);

            if (!request.interviewScheduledAt().isAfter(now)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A entrevista deve ser agendada "
                        + "para uma data futura."
                );
            }

            String mode = clean(
                request.interviewMode()
            );

            if (mode == null
                    || !Set.of("PRESENTIAL", "REMOTE")
                        .contains(mode)) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A entrevista deve ser "
                        + "PRESENTIAL ou REMOTE."
                );
            }

            String location = clean(
                request.interviewLocation()
            );

            if (location == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Indica o local ou o link da entrevista."
                );
            }

            if (location.length() > 500) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O local ou link ultrapassa "
                        + "500 caracteres."
                );
            }

            String instructions = clean(
                request.interviewInstructions()
            );

            if (instructions != null
                    && instructions.length() > 1000) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "As instruções não podem ultrapassar "
                        + "1000 caracteres."
                );
            }

            application.setInterviewScheduledAt(
                request.interviewScheduledAt()
            );

            application.setInterviewMode(mode);
            application.setInterviewLocation(location);
            application.setInterviewInstructions(instructions);
        }

        // =====================================
        // OBSERVAÇÕES E DECISÃO
        // =====================================

        String feedback = clean(
            request.feedback()
        );

        if (feedback != null && feedback.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O comentário não pode ultrapassar "
                    + "1000 caracteres."
            );
        }

        // Rejeição exige motivo.
        if (newStatus == ApplicationStatus.REJECTED
                && feedback == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Indica o motivo da rejeição."
            );
        }

        if (feedback != null) {
            application.setFeedback(feedback);
        }

        if (newStatus == ApplicationStatus.ACCEPTED
                || newStatus == ApplicationStatus.REJECTED) {

            application.setDecidedAt(
                LocalDateTime.now(ZONE)
            );

            application.setDecidedBy(user);
        }

        // =====================================
        // GUARDAR ESTADO
        // =====================================

        application.setStatus(newStatus);

        Application saved =
            applicationRepository.saveAndFlush(application);

        // =====================================
        // REGISTAR HISTÓRICO
        // =====================================

        ApplicationStatusHistory history =
            new ApplicationStatusHistory();

        history.setApplication(saved);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(user);

        history.setObservation(
            buildObservation(newStatus, feedback)
        );

        historyRepository.save(history);

        // =====================================
        // NOTIFICAR ESTUDANTE
        // =====================================

        NotificationType type =
            newStatus == ApplicationStatus.INTERVIEW_SCHEDULED
                ? NotificationType.INTERVIEW_SCHEDULED
                : NotificationType.APPLICATION_STATUS_CHANGED;

        notificationService.create(
            saved.getStudent().getUser(),
            type,
            "Actualização da candidatura",
            buildNotificationMessage(saved),
            "/student/applications/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // HISTÓRICO DA CANDIDATURA
    // =====================================

    @Transactional(readOnly = true)
    public List<ApplicationStatusHistoryResponse> getHistory(
            Jwt jwt,
            Long applicationId) {

        User user = getCompanyUser(jwt);

        findOwnedApplication(
            user.getId(),
            applicationId
        );

        return historyRepository
            .findByApplicationIdOrderByCreatedAtAscIdAsc(
                applicationId
            )
            .stream()
            .map(history ->
                new ApplicationStatusHistoryResponse(
                    history.getId(),
                    history.getApplication().getId(),
                    history.getPreviousStatus(),
                    history.getNewStatus(),
                    history.getObservation(),
                    history.getCreatedAt()
                )
            )
            .toList();
    }

    // =====================================
    // VALIDAR TRANSIÇÕES
    // =====================================

    private void validateTransition(
            ApplicationStatus current,
            ApplicationStatus next) {

        boolean allowed = switch (current) {

            case SUBMITTED ->
                next == ApplicationStatus.UNDER_REVIEW
                || next == ApplicationStatus.REJECTED;

            case UNDER_REVIEW ->
                next == ApplicationStatus.SHORTLISTED
                || next == ApplicationStatus.REJECTED;

            case SHORTLISTED ->
                next == ApplicationStatus.INTERVIEW_SCHEDULED
                || next == ApplicationStatus.REJECTED;

            case INTERVIEW_SCHEDULED ->
                next == ApplicationStatus.INTERVIEW_COMPLETED
                || next == ApplicationStatus.REJECTED;

            case INTERVIEW_COMPLETED ->
                next == ApplicationStatus.ACCEPTED
                || next == ApplicationStatus.REJECTED;

            case ACCEPTED,
                 REJECTED,
                 WITHDRAWN,
                 CANCELLED -> false;
        };

        if (!allowed) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Transição de candidatura inválida: "
                    + current + " → " + next
            );
        }
    }

    // =====================================
    // CONSULTAR CANDIDATURA DA EMPRESA
    // =====================================

    private Application findOwnedApplication(
            Long companyId,
            Long applicationId) {

        return applicationRepository
            .findByIdAndJobCompanyId(
                applicationId,
                companyId
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidatura não encontrada."
            ));
    }

    // =====================================
    // LIMPAR TEXTO
    // =====================================

    private String clean(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // =====================================
    // CONSTRUIR OBSERVAÇÃO
    // =====================================

    private String buildObservation(
            ApplicationStatus status,
            String feedback) {

        String label = switch (status) {

            case SUBMITTED ->
                "Candidatura submetida.";

            case UNDER_REVIEW ->
                "Candidatura em análise.";

            case SHORTLISTED ->
                "Candidato pré-seleccionado.";

            case INTERVIEW_SCHEDULED ->
                "Entrevista agendada.";

            case INTERVIEW_COMPLETED ->
                "Entrevista realizada.";

            case ACCEPTED ->
                "Candidatura aceite.";

            case REJECTED ->
                "Candidatura rejeitada.";

            case WITHDRAWN ->
                "Candidatura retirada.";

            case CANCELLED ->
                "Candidatura cancelada.";
        };

        String observation = feedback == null
            ? label
            : label + " " + feedback;

        return observation.length() > 1000
            ? observation.substring(0, 1000)
            : observation;
    }

    // =====================================
    // CONSTRUIR MENSAGEM DE NOTIFICAÇÃO
    // =====================================

    private String buildNotificationMessage(
            Application application) {

        String title =
            application.getJob().getTitle();

        return switch (application.getStatus()) {

            case UNDER_REVIEW ->
                "A tua candidatura à vaga \""
                    + title
                    + "\" está em análise.";

            case SHORTLISTED ->
                "Foste pré-seleccionado para a vaga \""
                    + title
                    + "\".";

            case INTERVIEW_SCHEDULED ->
                "Foi agendada uma entrevista para a vaga \""
                    + title
                    + "\" em "
                    + application.getInterviewScheduledAt()
                    + ". Consulta os detalhes da candidatura.";

            case INTERVIEW_COMPLETED ->
                "A entrevista da vaga \""
                    + title
                    + "\" foi registada como realizada.";

            case ACCEPTED ->
                "Parabéns! A tua candidatura à vaga \""
                    + title
                    + "\" foi aceite pela empresa. "
                    + "Deves tratar a documentação "
                    + "junto da área competente do ISPTEC.";

            case REJECTED ->
                "A tua candidatura à vaga \""
                    + title
                    + "\" foi rejeitada. Consulta o motivo.";

            default ->
                "O estado da tua candidatura à vaga \""
                    + title
                    + "\" foi actualizado.";
        };
    }

    // =====================================
    // CONVERTER PARA DTO
    // =====================================

    private ApplicationResponse toResponse(
            Application application) {

        Student student = application.getStudent();

        Job job = application.getJob();

        Company company = job.getCompany();

        String companyName =
            company.getTradeName();

        if (companyName == null || companyName.isBlank()) {
            companyName = company.getLegalName();
        }

        return new ApplicationResponse(
            application.getId(),

            student.getId(),
            student.getUser().getName(),

            job.getId(),
            job.getTitle(),

            company.getId(),
            companyName,

            application.getStatus(),
            application.getMotivationLetter(),
            application.getFeedback(),

            application.getInterviewScheduledAt(),
            application.getInterviewMode(),
            application.getInterviewLocation(),
            application.getInterviewInstructions(),

            application.getDecidedAt(),

            application.getSubmittedAt(),
            application.getUpdatedAt()
        );
    }
}
