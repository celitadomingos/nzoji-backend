package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.CreateInternshipRequest;
import ao.co.nzoji.dto.request.InternshipDecisionRequest;
import ao.co.nzoji.dto.request.UpdateInternshipDetailsRequest;
import ao.co.nzoji.dto.response.InternshipResponse;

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
public class CompanyInternshipService {

    private static final ZoneId ZONE =
        ZoneId.of("Africa/Luanda");

    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;

    public CompanyInternshipService(
            InternshipRepository internshipRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ApplicationRepository applicationRepository,
            StudentRepository studentRepository) {

        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
    }


    // =====================================
    // REGISTAR ESTÁGIO PELA EMPRESA
    // =====================================

    @Transactional
    public InternshipResponse createInternship(
            Jwt jwt,
            Long applicationId,
            CreateInternshipRequest request) {

        // =====================================
        // EMPRESA AUTENTICADA
        // =====================================

        User companyUser = getCompanyUser(jwt);

        // =====================================
        // CONSULTAR CANDIDATURA
        // =====================================

        Application application = applicationRepository
            .findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidatura não encontrada."
            ));

        // =====================================
        // VALIDAR PROPRIEDADE DA VAGA
        // =====================================

        Long ownerId = application
            .getJob()
            .getCompany()
            .getId();

        if (!ownerId.equals(companyUser.getId())) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidatura não encontrada para esta empresa."
            );
        }

        // =====================================
        // BLOQUEAR ESTUDANTE
        // =====================================

        Long studentId = application.getStudent().getId();

        studentRepository.findByIdForUpdate(studentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estudante não encontrado."
            ));

        // =====================================
        // VALIDAR CANDIDATURA ACEITE
        // =====================================

        if (application.getStatus()
                != ApplicationStatus.ACCEPTED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Só é possível registar um estágio "
                    + "quando a candidatura estiver aceite."
            );
        }

        // =====================================
        // IMPEDIR DUPLICAÇÃO
        // =====================================

        if (internshipRepository.existsByApplicationId(
                applicationId)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Já existe um estágio associado "
                    + "a esta candidatura."
            );
        }

        // =====================================
        // IMPEDIR ESTÁGIOS SIMULTÂNEOS
        // =====================================

        List<InternshipStatus> blockingStatuses = List.of(
            InternshipStatus.PENDING_FORMALIZATION,
            InternshipStatus.READY_TO_START,
            InternshipStatus.ACTIVE
        );

        if (internshipRepository
                .existsByApplicationStudentIdAndStatusIn(
                    studentId,
                    blockingStatuses)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "O estudante já possui um estágio "
                    + "pendente ou em curso."
            );
        }

        // =====================================
        // VALIDAR PEDIDO
        // =====================================

        if (request == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Os dados do estágio são obrigatórios."
            );
        }

        LocalDate expectedStartDate =
            request.expectedStartDate();

        LocalDate expectedEndDate =
            request.expectedEndDate();

        if (expectedStartDate == null
                || expectedEndDate == null
                || !expectedEndDate.isAfter(expectedStartDate)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data prevista de conclusão deve "
                    + "ser posterior à data prevista de início."
            );
        }

        if (isBlank(request.internshipSupervisor())
                || isBlank(request.internshipLocation())
                || isBlank(request.activitiesDescription())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Preenche o supervisor, o local "
                    + "e as actividades do estágio."
            );
        }

        // =====================================
        // CRIAR ESTÁGIO
        // =====================================

        Internship internship = new Internship();

        internship.setApplication(application);

        internship.setStatus(
            InternshipStatus.PENDING_FORMALIZATION
        );

        internship.setExpectedStartDate(expectedStartDate);
        internship.setExpectedEndDate(expectedEndDate);

        internship.setInternshipSupervisor(
            request.internshipSupervisor().trim()
        );

        internship.setSupervisorContact(
            trimOrNull(request.supervisorContact())
        );

        internship.setInternshipLocation(
            request.internshipLocation().trim()
        );

        internship.setActivitiesDescription(
            request.activitiesDescription().trim()
        );

        // =====================================
        // GUARDAR NA BASE DE DADOS
        // =====================================

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        // =====================================
        // NOTIFICAR ESTUDANTE E EXTENSÃO
        // =====================================

        notifyStudentAndExtension(
            saved,
            "Estágio registado",
            "A empresa registou o estágio associado "
                + "à candidatura aceite. "
                + "A formalização está pendente "
                + "de confirmação pela Extensão."
        );

        return toResponse(saved);
    }


    // =====================================
    // AUTENTICAÇÃO DA EMPRESA
    // =====================================

    private User getCompanyUser(Jwt jwt) {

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
    // LISTAR ESTÁGIOS DA EMPRESA
    // =====================================

    @Transactional(readOnly = true)
    public List<InternshipResponse> getMyInternships(Jwt jwt) {

        User user = getCompanyUser(jwt);

        return internshipRepository
            .findByApplicationJobCompanyIdOrderByCreatedAtDesc(
                user.getId()
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR ESTÁGIO DA EMPRESA
    // =====================================

    @Transactional(readOnly = true)
    public InternshipResponse getMyInternship(
            Jwt jwt,
            Long internshipId) {

        User user = getCompanyUser(jwt);

        Internship internship = findOwnedInternship(
            internshipId,
            user.getId()
        );

        return toResponse(internship);
    }

    // =====================================
    // ACTUALIZAR CONDIÇÕES DO ESTÁGIO
    // =====================================

    @Transactional
    public InternshipResponse updateDetails(
            Jwt jwt,
            Long internshipId,
            UpdateInternshipDetailsRequest request) {

        User user = getCompanyUser(jwt);

        Internship internship = findOwnedInternship(
            internshipId,
            user.getId()
        );

        // Os dados só podem ser alterados
        // enquanto a formalização está pendente.
        requireStatus(
            internship,
            InternshipStatus.PENDING_FORMALIZATION
        );

        if (request.expectedStartDate() == null
                || request.expectedEndDate() == null
                || !request.expectedEndDate().isAfter(
                    request.expectedStartDate())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data prevista de fim deve ser "
                    + "posterior à data prevista de início."
            );
        }

        if (isBlank(request.internshipSupervisor())
                || isBlank(request.internshipLocation())
                || isBlank(request.activitiesDescription())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Preenche o supervisor, o local "
                    + "e as actividades do estágio."
            );
        }

        internship.setExpectedStartDate(
            request.expectedStartDate()
        );

        internship.setExpectedEndDate(
            request.expectedEndDate()
        );

        internship.setInternshipSupervisor(
            request.internshipSupervisor().trim()
        );

        internship.setSupervisorContact(
            trimOrNull(request.supervisorContact())
        );

        internship.setInternshipLocation(
            request.internshipLocation().trim()
        );

        internship.setActivitiesDescription(
            request.activitiesDescription().trim()
        );

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        return toResponse(saved);
    }

    // =====================================
    // CONFIRMAR INÍCIO DO ESTÁGIO
    // =====================================

    @Transactional
    public InternshipResponse start(
            Jwt jwt,
            Long internshipId,
            InternshipDecisionRequest request) {

        User user = getCompanyUser(jwt);

        Internship internship = findOwnedInternship(
            internshipId,
            user.getId()
        );

        requireStatus(
            internship,
            InternshipStatus.READY_TO_START
        );

        LocalDate startDate = request == null
            ? null
            : request.date();

        if (startDate == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Indica a data efectiva de início."
            );
        }

        if (startDate.isAfter(LocalDate.now(ZONE))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Não é possível confirmar "
                    + "uma data de início futura."
            );
        }

        if (internship.getExpectedEndDate() != null
                && startDate.isAfter(
                    internship.getExpectedEndDate())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data de início ultrapassa "
                    + "a data prevista de conclusão."
            );
        }

        internship.setStartDate(startDate);
        internship.setStatus(InternshipStatus.ACTIVE);

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        notifyStudentAndExtension(
            saved,
            "Estágio iniciado",
            "A empresa confirmou o início do estágio."
        );

        return toResponse(saved);
    }

    // =====================================
    // REGISTAR CONCLUSÃO DO ESTÁGIO
    // =====================================

    @Transactional
    public InternshipResponse complete(
            Jwt jwt,
            Long internshipId,
            InternshipDecisionRequest request) {

        User user = getCompanyUser(jwt);

        Internship internship = findOwnedInternship(
            internshipId,
            user.getId()
        );

        requireStatus(
            internship,
            InternshipStatus.ACTIVE
        );

        LocalDate endDate = request == null
            ? null
            : request.date();

        if (endDate == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Indica a data efectiva de conclusão."
            );
        }

        if (endDate.isAfter(LocalDate.now(ZONE))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Não é possível registar "
                    + "uma conclusão futura."
            );
        }

        if (internship.getStartDate() == null
                || endDate.isBefore(
                    internship.getStartDate())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A data de conclusão não pode "
                    + "ser anterior ao início."
            );
        }

        internship.setEndDate(endDate);
        internship.setStatus(InternshipStatus.COMPLETED);

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        notifyStudentAndExtension(
            saved,
            "Estágio concluído",
            "A empresa registou a conclusão do estágio."
        );

        return toResponse(saved);
    }

    // =====================================
    // CONSULTAR APENAS ESTÁGIOS DA EMPRESA
    // =====================================

    private Internship findOwnedInternship(
            Long internshipId,
            Long companyId) {

        Internship internship = internshipRepository
            .findById(internshipId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estágio não encontrado."
            ));

        Long ownerId = internship.getApplication()
            .getJob()
            .getCompany()
            .getId();

        if (!ownerId.equals(companyId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estágio não encontrado."
            );
        }

        return internship;
    }

    private void requireStatus(
            Internship internship,
            InternshipStatus expected) {

        if (internship.getStatus() != expected) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Operação não permitida no estado "
                    + internship.getStatus()
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trimOrNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    // =====================================
    // NOTIFICAR ESTUDANTE E EXTENSÃO
    // =====================================

    private void notifyStudentAndExtension(
            Internship internship,
            String title,
            String message) {

        Application application =
            internship.getApplication();

        User student =
            application.getStudent().getUser();

        notificationService.create(
            student,
            NotificationType.APPLICATION_STATUS_CHANGED,
            title,
            message,
            "/student/internships/" + internship.getId()
        );

        notificationService.notifyRole(
            Role.EXTENSION,
            NotificationType.APPLICATION_STATUS_CHANGED,
            title,
            message,
            "/extension/internships/" + internship.getId()
        );
    }

    // =====================================
    // CONVERTER PARA DTO
    // =====================================

    private InternshipResponse toResponse(
            Internship internship) {

        Application application =
            internship.getApplication();

        Job job = application.getJob();
        Company company = job.getCompany();

        String companyName =
            trimOrNull(company.getTradeName());

        if (companyName == null) {
            companyName = company.getLegalName();
        }

        User formalizer =
            internship.getFormalizedBy();

        return new InternshipResponse(
            internship.getId(),
            application.getId(),

            application.getStudent().getId(),
            application.getStudent().getUser().getName(),

            company.getId(),
            companyName,

            job.getId(),
            job.getTitle(),

            internship.getStatus(),

            internship.getExpectedStartDate(),
            internship.getStartDate(),
            internship.getExpectedEndDate(),
            internship.getEndDate(),

            internship.getInternshipSupervisor(),
            internship.getSupervisorContact(),
            internship.getInternshipLocation(),
            internship.getActivitiesDescription(),

            internship.getFormalizedAt(),
            formalizer != null
                ? formalizer.getName()
                : null,

            internship.getCancellationReason(),
            internship.getCancelledAt(),

            internship.getCreatedAt(),
            internship.getUpdatedAt()
        );
    }
}
