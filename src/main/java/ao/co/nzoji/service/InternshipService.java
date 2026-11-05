
package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.InternshipDecisionRequest;
import ao.co.nzoji.dto.response.InternshipResponse;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InternshipService {

    private static final ZoneId ZONE =
        ZoneId.of("Africa/Luanda");

    private static final List<InternshipStatus> BLOCKING_STATUSES =
        List.of(
            InternshipStatus.PENDING_FORMALIZATION,
            InternshipStatus.READY_TO_START,
            InternshipStatus.ACTIVE
        );

    private final InternshipRepository internshipRepository;
    private final ApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public InternshipService(
            InternshipRepository internshipRepository,
            ApplicationRepository applicationRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.internshipRepository = internshipRepository;
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =====================================
    // AUTENTICAÇÃO DA EXTENSÃO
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
    // CONFIRMAR FORMALIZAÇÃO
    // =====================================

    @Transactional
    public InternshipResponse confirmFormalization(
            Jwt jwt,
            Long internshipId) {

        User extension = getExtension(jwt);

        Internship internship = findInternship(internshipId);

        requireStatus(
            internship,
            InternshipStatus.PENDING_FORMALIZATION
        );

        // A Extensão regista a confirmação
        // recebida da área institucional competente.
        internship.setFormalizedAt(LocalDateTime.now(ZONE));
        internship.setFormalizedBy(extension);

        internship.setReviewedAt(LocalDateTime.now(ZONE));
        internship.setReviewedBy(extension);

        internship.setStatus(
            InternshipStatus.READY_TO_START
        );

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        notifyParticipants(
            saved,
            "Formalização confirmada",
            "A formalização do estágio foi confirmada. "
                + "O início poderá ser registado pela empresa."
        );

        return toResponse(saved);
    }

    // =====================================
    // CANCELAR ESTÁGIO
    // =====================================

    @Transactional
    public InternshipResponse cancel(
            Jwt jwt,
            Long internshipId,
            InternshipDecisionRequest request) {

        User extension = getExtension(jwt);

        Internship internship = findInternship(internshipId);

        if (!BLOCKING_STATUSES.contains(
                internship.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Este estágio não pode ser cancelado "
                    + "no estado actual."
            );
        }

        String reason = request == null
            ? null
            : trimOrNull(request.reason());

        if (reason == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O motivo do cancelamento é obrigatório."
            );
        }

        if (reason.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O motivo não pode ultrapassar "
                    + "1000 caracteres."
            );
        }

        internship.setStatus(InternshipStatus.CANCELLED);
        internship.setCancellationReason(reason);
        internship.setCancelledAt(LocalDateTime.now(ZONE));
        internship.setCancelledBy(extension);

        Internship saved =
            internshipRepository.saveAndFlush(internship);

        notifyParticipants(
            saved,
            "Estágio cancelado",
            "O estágio foi cancelado. Motivo: " + reason
        );

        return toResponse(saved);
    }

    // =====================================
    // CONSULTAR TODOS OS ESTÁGIOS
    // =====================================

    @Transactional(readOnly = true)
    public List<InternshipResponse> getAll(
            Jwt jwt,
            InternshipStatus status) {

        getExtension(jwt);

        List<Internship> internships = status == null
            ? internshipRepository.findAll()
            : internshipRepository
                .findByStatusOrderByCreatedAtDesc(status);

        return internships.stream()
            .sorted(
                Comparator.comparing(
                    Internship::getCreatedAt,
                    Comparator.nullsLast(
                        Comparator.reverseOrder()
                    )
                )
            )
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR DETALHES
    // =====================================

    @Transactional(readOnly = true)
    public InternshipResponse getById(
            Jwt jwt,
            Long internshipId) {

        getExtension(jwt);

        return toResponse(findInternship(internshipId));
    }

    // =====================================
    // MÉTODOS AUXILIARES
    // =====================================

    private Internship findInternship(Long id) {

        return internshipRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estágio não encontrado."
            ));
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

    private String trimOrNull(String value) {
        return value == null || value.isBlank()
            ? null
            : value.trim();
    }

    // =====================================
    // NOTIFICAR ESTUDANTE E EMPRESA
    // =====================================

    private void notifyParticipants(
            Internship internship,
            String title,
            String message) {

        Application application =
            internship.getApplication();

        User student =
            application.getStudent().getUser();

        User company =
            application.getJob().getCompany().getUser();

        notificationService.create(
            student,
            NotificationType.APPLICATION_STATUS_CHANGED,
            title,
            message,
            "/student/internships/" + internship.getId()
        );

        notificationService.create(
            company,
            NotificationType.APPLICATION_STATUS_CHANGED,
            title,
            message,
            "/company/internships/" + internship.getId()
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