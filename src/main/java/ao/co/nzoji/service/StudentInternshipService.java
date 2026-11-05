package ao.co.nzoji.service;

import ao.co.nzoji.dto.response.InternshipResponse;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Application;
import ao.co.nzoji.model.Company;
import ao.co.nzoji.model.Internship;
import ao.co.nzoji.model.Job;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;

import ao.co.nzoji.repository.InternshipRepository;
import ao.co.nzoji.repository.UserRepository;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentInternshipService {

    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;

    public StudentInternshipService(
            InternshipRepository internshipRepository,
            UserRepository userRepository) {

        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
    }

    // =====================================
    // IDENTIFICAR ESTUDANTE AUTENTICADO
    // =====================================

    private User getAuthenticatedStudent(Jwt jwt) {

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

        return user;
    }

    // =====================================
    // LISTAR OS MEUS ESTÁGIOS
    // =====================================

    @Transactional(readOnly = true)
    public List<InternshipResponse> getMyInternships(Jwt jwt) {

        User user = getAuthenticatedStudent(jwt);

        return internshipRepository
            .findByApplicationStudentUserIdOrderByCreatedAtDesc(
                user.getId()
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONSULTAR UM ESTÁGIO
    // =====================================

    @Transactional(readOnly = true)
    public InternshipResponse getMyInternship(
            Jwt jwt,
            Long internshipId) {

        User user = getAuthenticatedStudent(jwt);

        Internship internship = internshipRepository
            .findById(internshipId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estágio não encontrado."
            ));

        // Obter o ID do User associado ao
        // Student que pertence à candidatura.
        Long ownerUserId = internship
            .getApplication()
            .getStudent()
            .getUser()
            .getId();

        // Segurança: o Estudante só pode
        // consultar os seus próprios estágios.
        if (!ownerUserId.equals(user.getId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Estágio não encontrado."
            );
        }

        return toResponse(internship);
    }

    // =====================================
    // CONVERTER ENTIDADE PARA DTO
    // =====================================

    private InternshipResponse toResponse(
            Internship internship) {

        Application application =
            internship.getApplication();

        Job job = application.getJob();

        Company company = job.getCompany();

        String companyName = company.getTradeName();

        if (companyName == null || companyName.isBlank()) {
            companyName = company.getLegalName();
        }

        User formalizer = internship.getFormalizedBy();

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
