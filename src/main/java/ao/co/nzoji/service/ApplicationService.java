package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.CreateApplicationRequest;
import ao.co.nzoji.dto.response.ApplicationResponse;
import ao.co.nzoji.dto.response.ApplicationStatusHistoryResponse;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final StudentRepository studentRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final JobEligibilityService eligibilityService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            StudentRepository studentRepository,
            JobRepository jobRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            JobEligibilityService eligibilityService) {

        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.studentRepository = studentRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.eligibilityService = eligibilityService;
    }

    // =====================================
    // IDENTIFICAR ESTUDANTE AUTENTICADO
    // =====================================

    private Student getAuthenticatedStudent(Jwt jwt) {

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
                "O teu perfil precisa de aprovação da Extensão."
            );
        }

        return student;
    }

    // =====================================
    // CANDIDATAR-SE A UMA VAGA
    // =====================================

    @Transactional
    public ApplicationResponse apply(
            Jwt jwt,
            Long jobId,
            CreateApplicationRequest request) {

        Student student = getAuthenticatedStudent(jwt);

        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Vaga não encontrada."
            ));

        // A vaga deve estar publicada
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta vaga não está disponível para candidaturas."
            );
        }

        // A empresa deve continuar aprovada
        if (job.getCompany().getStatus()
                != ProfileStatus.APPROVED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta vaga está temporariamente indisponível."
            );
        }

        // Verificar prazo
        LocalDate today = LocalDate.now(
            ZoneId.of("Africa/Luanda")
        );

        if (job.getApplicationDeadline() == null
                || job.getApplicationDeadline().isBefore(today)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "O prazo desta vaga já terminou."
            );
        }

        // Validar critérios académicos
        String eligibilityError =
            eligibilityService.checkEligibility(student, job);

        if (eligibilityError != null) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                eligibilityError
            );
        }

        // Impedir candidaturas duplicadas
        if (applicationRepository.existsByStudentIdAndJobId(
                student.getId(), jobId)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Já te candidataste a esta vaga."
            );
        }

        // Impedir novas candidaturas após aceitação,
        // salvo autorização da Extensão
        boolean alreadyAccepted =
            applicationRepository.existsByStudentIdAndStatusIn(
                student.getId(),
                List.of(ApplicationStatus.ACCEPTED)
            );

        if (alreadyAccepted
                && !student.isReapplicationAuthorized()) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Já tens uma candidatura aceite. "
                    + "Contacta a Extensão para solicitar "
                    + "autorização de recandidatura."
            );
        }

        // Criar candidatura
        Application application = new Application();

        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.SUBMITTED);

        if (request != null) {
            application.setMotivationLetter(
                request.motivationLetter() == null
                    ? null
                    : request.motivationLetter().trim()
            );
        }

        Application saved =
            applicationRepository.saveAndFlush(application);

        // Registar primeiro evento do histórico
        ApplicationStatusHistory history =
            new ApplicationStatusHistory();

        history.setApplication(saved);
        history.setPreviousStatus(null);
        history.setNewStatus(ApplicationStatus.SUBMITTED);
        history.setChangedBy(student.getUser());
        history.setObservation("Candidatura submetida.");

        historyRepository.save(history);

        // Notificar a empresa
        notificationService.create(
            job.getCompany().getUser(),
            NotificationType.APPLICATION_RECEIVED,
            "Nova candidatura recebida",
            "Recebeste uma candidatura para a vaga \""
                + job.getTitle() + "\".",
            "/company/applications/" + saved.getId()
        );

        return toResponse(saved);
    }

    // =====================================
    // LISTAR AS MINHAS CANDIDATURAS
    // =====================================

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(Jwt jwt) {

        Student student = getAuthenticatedStudent(jwt);

        return applicationRepository
            .findByStudentIdOrderBySubmittedAtDesc(student.getId())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR UMA CANDIDATURA
    // =====================================

    @Transactional(readOnly = true)
    public ApplicationResponse getMyApplication(
            Jwt jwt,
            Long applicationId) {

        Student student = getAuthenticatedStudent(jwt);

        Application application = applicationRepository
            .findByIdAndStudentId(
                applicationId,
                student.getId()
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidatura não encontrada."
            ));

        return toResponse(application);
    }

    // =====================================
    // CONSULTAR HISTÓRICO DA CANDIDATURA
    // =====================================

    @Transactional(readOnly = true)
    public List<ApplicationStatusHistoryResponse> getMyHistory(
            Jwt jwt,
            Long applicationId) {

        Student student = getAuthenticatedStudent(jwt);

        // Confirmar que a candidatura pertence
        // ao estudante autenticado
        applicationRepository.findByIdAndStudentId(
            applicationId,
            student.getId()
        ).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Candidatura não encontrada."
        ));

        return historyRepository
            .findByApplicationIdOrderByCreatedAtAscIdAsc(applicationId)
            .stream()
            .map(history -> new ApplicationStatusHistoryResponse(
                history.getId(),
                history.getApplication().getId(),
                history.getPreviousStatus(),
                history.getNewStatus(),
                history.getObservation(),
                history.getCreatedAt()
            ))
            .toList();
    }

    // =====================================
    // CONVERTER ENTIDADE PARA DTO
    // =====================================

    private ApplicationResponse toResponse(
            Application application) {

        Student student = application.getStudent();
        Job job = application.getJob();
        Company company = job.getCompany();

        String companyName = company.getTradeName();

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


    // =====================================
    // RETIRAR CANDIDATURA
    // =====================================

    @Transactional
    public ApplicationResponse withdrawApplication(
            Jwt jwt,
            Long applicationId) {

        // Verificar a identidade do utilizador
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

        if (user.getRole() != Role.STUDENT
                || user.getAccountStatus() != AccountStatus.ACTIVE) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Operação não permitida."
            );
        }

        // Procurar apenas candidaturas do próprio estudante
        Application application = applicationRepository
            .findByIdAndStudentId(applicationId, user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidatura não encontrada."
            ));

        ApplicationStatus previousStatus = application.getStatus();

        boolean canWithdraw = switch (previousStatus) {
            case SUBMITTED,
                UNDER_REVIEW,
                SHORTLISTED,
                INTERVIEW_SCHEDULED,
                INTERVIEW_COMPLETED -> true;

            case ACCEPTED,
                REJECTED,
                WITHDRAWN,
                CANCELLED -> false;
        };

        if (!canWithdraw) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta candidatura não pode ser retirada "
                    + "no estado actual."
            );
        }

        // Actualizar estado
        application.setStatus(ApplicationStatus.WITHDRAWN);

        Application saved =
            applicationRepository.saveAndFlush(application);

        // =====================================
        // REGISTAR HISTÓRICO
        // =====================================

        ApplicationStatusHistory history =
            new ApplicationStatusHistory();

        history.setApplication(saved);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(ApplicationStatus.WITHDRAWN);
        history.setChangedBy(user);
        history.setObservation(
            "Candidatura retirada pelo estudante."
        );

        historyRepository.save(history);

        // =====================================
        // NOTIFICAR EMPRESA
        // =====================================

        notificationService.create(
            saved.getJob().getCompany().getUser(),
            NotificationType.APPLICATION_STATUS_CHANGED,
            "Candidatura retirada",
            "O estudante " + user.getName()
                + " retirou a candidatura à vaga \""
                + saved.getJob().getTitle() + "\".",
            "/company/applications/" + saved.getId()
        );

        return toResponse(saved);
    }

}
