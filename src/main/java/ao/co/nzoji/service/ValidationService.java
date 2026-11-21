
package ao.co.nzoji.service;

import ao.co.nzoji.dto.response.CompanyValidationHistoryResponse;
import ao.co.nzoji.dto.response.CompanyValidationResponse;
import ao.co.nzoji.dto.response.StudentValidationResponse;
import ao.co.nzoji.dto.response.ValidationHistoryResponse;

import ao.co.nzoji.model.*;
import ao.co.nzoji.repository.CompanyRepository;
import ao.co.nzoji.repository.CompanyValidationHistoryRepository;
import ao.co.nzoji.repository.StudentRepository;
import ao.co.nzoji.repository.UserRepository;
import ao.co.nzoji.repository.ValidationRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.core.io.Resource;


@Service
public class ValidationService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ValidationRepository validationRepository;
    private final NotificationService notificationService;

    private final CompanyRepository companyRepository;
    private final CompanyValidationHistoryRepository companyHistoryRepository;
    private final FileStorageService fileStorageService;

    // =====================================
    // CONSTRUTOR
    // =====================================

    public ValidationService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            ValidationRepository validationRepository,
            NotificationService notificationService,
            CompanyRepository companyRepository,
            CompanyValidationHistoryRepository companyHistoryRepository,
            FileStorageService fileStorageService) {

        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.validationRepository = validationRepository;
        this.notificationService = notificationService;
        this.companyRepository = companyRepository;
        this.companyHistoryRepository = companyHistoryRepository;
        this.fileStorageService = fileStorageService;
    }

    // =====================================
    // IDENTIFICAR UTILIZADOR DA EXTENSÃO
    // =====================================

    private User getExtensionUser(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "É necessário iniciar sessão."
            );
        }

        User user = userRepository.findByEmail(
            jwt.getSubject()
        ).orElseThrow(() -> new ResponseStatusException(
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
                "Conta bloqueada."
            );
        }

        return user;
    }

    // =====================================
    // LISTAR ESTUDANTES POR ESTADO
    // =====================================

    @Transactional(readOnly = true)
    public List<StudentValidationResponse> getStudents(
            Jwt jwt,
            ProfileStatus status) {

        getExtensionUser(jwt);

        List<Student> students =
            status == null
                ? studentRepository.findAll()
                : studentRepository.findByStatus(status);

        return students.stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================
    // CONSULTAR UM ESTUDANTE
    // =====================================

    @Transactional(readOnly = true)
    public StudentValidationResponse getStudent(
            Jwt jwt,
            Long studentId) {

        getExtensionUser(jwt);

        Student student = findStudent(studentId);

        return toResponse(student);
    }

    // =====================================
    // APROVAR PERFIL DO ESTUDANTE
    // =====================================

    
    @Transactional
    public StudentValidationResponse approveStudent(
            Jwt jwt,
            Long studentId) {

        User extension = getExtensionUser(jwt);
        Student student = findStudent(studentId);

        requirePendingReview(student);

        ProfileStatus previousStatus = student.getStatus();

        student.setStatus(ProfileStatus.APPROVED);
        student.setRejectionReason(null);

        registerDecision(student, extension);

        Student saved = studentRepository.save(student);

        saveHistory(
            saved,
            previousStatus,
            ProfileStatus.APPROVED,
            null,
            extension
        );

        // Notificar o estudante
        notificationService.create(
            saved.getUser(),
            NotificationType.PROFILE_APPROVED,
            "Perfil aprovado",
            "O teu perfil foi aprovado pela Extensão. "
                + "Já podes consultar as vagas disponíveis.",
            "/student/profile"
        );

        return toResponse(saved);
    }

    // =====================================
    // REJEITAR PERFIL DO ESTUDANTE
    // =====================================

    
    @Transactional
    public StudentValidationResponse rejectStudent(
            Jwt jwt,
            Long studentId,
            String reason) {

        User extension = getExtensionUser(jwt);
        Student student = findStudent(studentId);

        requirePendingReview(student);

        String validatedReason = requireReason(reason);
        ProfileStatus previousStatus = student.getStatus();

        student.setStatus(ProfileStatus.REJECTED);
        student.setRejectionReason(validatedReason);

        registerDecision(student, extension);

        Student saved = studentRepository.save(student);

        saveHistory(
            saved,
            previousStatus,
            ProfileStatus.REJECTED,
            validatedReason,
            extension
        );

        // Notificar a rejeição com motivo
        notificationService.create(
            saved.getUser(),
            NotificationType.PROFILE_REJECTED,
            "Perfil rejeitado",
            "A Extensão rejeitou o teu perfil. Motivo: "
                + validatedReason,
            "/student/profile"
        );

        return toResponse(saved);
    }

    // =====================================
    // SOLICITAR CORRECÇÕES AO ESTUDANTE
    // =====================================
   
    @Transactional
    public StudentValidationResponse requestCorrections(
            Jwt jwt,
            Long studentId,
            String reason) {

        User extension = getExtensionUser(jwt);
        Student student = findStudent(studentId);

        requirePendingReview(student);

        String validatedReason = requireReason(reason);
        ProfileStatus previousStatus = student.getStatus();

        student.setStatus(ProfileStatus.CORRECTION_REQUIRED);
        student.setRejectionReason(validatedReason);

        registerDecision(student, extension);

        Student saved = studentRepository.save(student);

        saveHistory(
            saved,
            previousStatus,
            ProfileStatus.CORRECTION_REQUIRED,
            validatedReason,
            extension
        );

        // Notificar o estudante para corrigir os dados
        notificationService.create(
            saved.getUser(),
            NotificationType.PROFILE_CORRECTION_REQUIRED,
            "Correcções necessárias no perfil",
            "A Extensão solicitou correcções. Motivo: "
                + validatedReason,
            "/student/profile"
        );

        return toResponse(saved);
    }

    // =====================================
    // CONSULTAR HISTÓRICO DO ESTUDANTE
    // =====================================

    @Transactional(readOnly = true)
    public List<ValidationHistoryResponse> getStudentHistory(
            Jwt jwt,
            Long studentId) {

        getExtensionUser(jwt);

        // Confirmar que o estudante existe
        findStudent(studentId);

        return validationRepository
            .findByStudentIdOrderByCreatedAtDescIdDesc(studentId)
            .stream()
            .map(history -> {

                User reviewer = history.getReviewedBy();

                return new ValidationHistoryResponse(
                    history.getId(),
                    history.getStudent().getId(),

                    history.getPreviousStatus(),
                    history.getNewStatus(),

                    history.getReason(),

                    reviewer != null
                        ? reviewer.getId()
                        : null,

                    reviewer != null
                        ? reviewer.getName()
                        : null,

                    history.getCreatedAt()
                );
            })
            .toList();
    }

    // =====================================
    // PROCURAR ESTUDANTE
    // =====================================

    private Student findStudent(Long id) {

        return studentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Perfil do estudante não encontrado."
            ));
    }

    // =====================================
    // VERIFICAR ESTADO PENDENTE
    // =====================================

    private void requirePendingReview(Student student) {

        if (student.getStatus()
                != ProfileStatus.PENDING_REVIEW) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "O perfil não está pendente de validação."
            );
        }
    }

    // =====================================
    // VALIDAR MOTIVO DA DECISÃO
    // =====================================

    private String requireReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "É obrigatório informar o motivo."
            );
        }

        String normalized = reason.trim();

        if (normalized.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "O motivo não pode ultrapassar 1000 caracteres."
            );
        }

        return normalized;
    }

    // =====================================
    // REGISTAR RESPONSÁVEL E DATA
    // =====================================

    private void registerDecision(
            Student student,
            User extension) {

        student.setReviewedAt(LocalDateTime.now());
        student.setReviewedBy(extension);
    }

    // =====================================
    // GUARDAR HISTÓRICO DA VALIDAÇÃO
    // =====================================

    private void saveHistory(
            Student student,
            ProfileStatus previousStatus,
            ProfileStatus newStatus,
            String reason,
            User reviewer) {

        ValidationHistory history = new ValidationHistory();

        history.setStudent(student);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setReason(reason);
        history.setReviewedBy(reviewer);

        validationRepository.save(history);
    }

    // =====================================
    // CONVERTER ESTUDANTE EM RESPOSTA
    // =====================================

    private StudentValidationResponse toResponse(
            Student student) {

        User reviewer = student.getReviewedBy();

        return new StudentValidationResponse(
            student.getId(),
            student.getUser().getName(),
            student.getUser().getEmail(),

            student.getStudentNumber(),
            student.getCourse(),
            student.getDepartment(),
            student.getAcademicYear(),
            student.getAcademicPeriod(),

            student.getPhone(),
            student.getSkills(),
            student.getAreasOfInterest(),

            hasFile(student.getProfileImagePath()),
            hasFile(student.getCvPath()),
            hasFile(student.getEnrollmentProofPath()),

            student.getStatus(),
            student.getRejectionReason(),

            student.getSubmittedAt(),
            student.getReviewedAt(),

            reviewer != null ? reviewer.getId() : null,
            reviewer != null ? reviewer.getName() : null
        );
    }

    // =====================================
    // VERIFICAR EXISTÊNCIA DE FICHEIRO
    // =====================================

    private boolean hasFile(String path) {
        return path != null && !path.isBlank();
    }

    
// =====================================
// LISTAR EMPRESAS
// =====================================

@Transactional(readOnly = true)
public List<CompanyValidationResponse> getCompanies(
        Jwt jwt,
        ProfileStatus status) {

    getExtensionUser(jwt);

    List<Company> companies =
        status == null
            ? companyRepository.findAll()
            : companyRepository.findByStatus(status);

    return companies.stream()
        .map(this::toCompanyResponse)
        .toList();
}

// =====================================
// CONSULTAR EMPRESA
// =====================================

@Transactional(readOnly = true)
public CompanyValidationResponse getCompany(
        Jwt jwt,
        Long companyId) {

    getExtensionUser(jwt);

    Company company = findCompany(companyId);

    return toCompanyResponse(company);
}

// =====================================
// APROVAR EMPRESA
// =====================================

@Transactional
public CompanyValidationResponse approveCompany(
        Jwt jwt,
        Long companyId) {

    User extension = getExtensionUser(jwt);
    Company company = findCompany(companyId);

    requireCompanyPending(company);

    ProfileStatus previousStatus = company.getStatus();

    company.setStatus(ProfileStatus.APPROVED);
    company.setRejectionReason(null);
    company.setReviewedAt(LocalDateTime.now());
    company.setReviewedBy(extension);

    Company saved = companyRepository.save(company);

    saveCompanyHistory(
        saved,
        previousStatus,
        ProfileStatus.APPROVED,
        null,
        extension
    );

    notificationService.create(
        saved.getUser(),
        NotificationType.COMPANY_APPROVED,
        "Empresa aprovada",
        "O perfil da tua empresa foi aprovado pela Extensão. "
            + "Já podes submeter vagas para aprovação.",
        "/company/profile"
    );

    return toCompanyResponse(saved);
}

// =====================================
// REJEITAR EMPRESA
// =====================================

@Transactional
public CompanyValidationResponse rejectCompany(
        Jwt jwt,
        Long companyId,
        String reason) {

    User extension = getExtensionUser(jwt);
    Company company = findCompany(companyId);

    requireCompanyPending(company);

    String validatedReason = requireReason(reason);
    ProfileStatus previousStatus = company.getStatus();

    company.setStatus(ProfileStatus.REJECTED);
    company.setRejectionReason(validatedReason);
    company.setReviewedAt(LocalDateTime.now());
    company.setReviewedBy(extension);

    Company saved = companyRepository.save(company);

    saveCompanyHistory(
        saved,
        previousStatus,
        ProfileStatus.REJECTED,
        validatedReason,
        extension
    );

    notificationService.create(
        saved.getUser(),
        NotificationType.COMPANY_REJECTED,
        "Empresa rejeitada",
        "A Extensão rejeitou o perfil da tua empresa. Motivo: "
            + validatedReason,
        "/company/profile"
    );

    return toCompanyResponse(saved);
}

// =====================================
// SOLICITAR CORRECÇÕES À EMPRESA
// =====================================

@Transactional
public CompanyValidationResponse requestCompanyCorrections(
        Jwt jwt,
        Long companyId,
        String reason) {

    User extension = getExtensionUser(jwt);
    Company company = findCompany(companyId);

    requireCompanyPending(company);

    String validatedReason = requireReason(reason);
    ProfileStatus previousStatus = company.getStatus();

    company.setStatus(ProfileStatus.CORRECTION_REQUIRED);
    company.setRejectionReason(validatedReason);
    company.setReviewedAt(LocalDateTime.now());
    company.setReviewedBy(extension);

    Company saved = companyRepository.save(company);

    saveCompanyHistory(
        saved,
        previousStatus,
        ProfileStatus.CORRECTION_REQUIRED,
        validatedReason,
        extension
    );

    notificationService.create(
        saved.getUser(),
        NotificationType.PROFILE_CORRECTION_REQUIRED,
        "Correcções no perfil da empresa",
        "A Extensão solicitou correcções. Motivo: "
            + validatedReason,
        "/company/profile"
    );

    return toCompanyResponse(saved);
}

// =====================================
// CONSULTAR HISTÓRICO DA EMPRESA
// =====================================

@Transactional(readOnly = true)
public List<CompanyValidationHistoryResponse> getCompanyHistory(
        Jwt jwt,
        Long companyId) {

    getExtensionUser(jwt);
    findCompany(companyId);

    return companyHistoryRepository
        .findByCompanyIdOrderByCreatedAtDescIdDesc(companyId)
        .stream()
        .map(history -> {

            User reviewer = history.getReviewedBy();

            return new CompanyValidationHistoryResponse(
                history.getId(),
                history.getCompany().getId(),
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
// MÉTODOS AUXILIARES DAS EMPRESAS
// =====================================

private Company findCompany(Long companyId) {

    return companyRepository.findById(companyId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Perfil da empresa não encontrado."
        ));
}

private void requireCompanyPending(Company company) {

    if (company.getStatus() != ProfileStatus.PENDING_REVIEW) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "A empresa não está pendente de validação."
        );
    }
}

    private void saveCompanyHistory(
            Company company,
            ProfileStatus previousStatus,
            ProfileStatus newStatus,
            String reason,
            User reviewer) {

        CompanyValidationHistory history =
            new CompanyValidationHistory();

        history.setCompany(company);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setReason(reason);
        history.setReviewedBy(reviewer);

        companyHistoryRepository.save(history);
    }

    private CompanyValidationResponse toCompanyResponse(
            Company company) {

        User reviewer = company.getReviewedBy();
        User user = company.getUser();

        return new CompanyValidationResponse(
            company.getId(),
            user.getName(),
            user.getEmail(),

            company.getLegalName(),
            company.getTradeName(),
            company.getNif(),
            company.getBusinessSector(),
            company.getCompanySize(),
            company.getDescription(),

            company.getProvince(),
            company.getMunicipality(),
            company.getAddress(),
            company.getPhone(),
            company.getWebsite(),
            company.getContactEmail(),

            company.getRepresentativeName(),
            company.getRepresentativePosition(),
            company.getRepresentativePhone(),

            hasFile(company.getLogoPath()),
            hasFile(company.getRegistrationDocumentPath()),
            hasFile(company.getNifDocumentPath()),

            company.getStatus(),
            company.getRejectionReason(),
            company.getSubmittedAt(),
            company.getReviewedAt(),

            reviewer != null ? reviewer.getId() : null,
            reviewer != null ? reviewer.getName() : null
        );
    }


    public Resource getStudentFile(
            Jwt jwt,
            Long studentId,
            String type) {

        // Confirmar que o perfil existe
        Student student = studentRepository
            .findById(studentId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Estudante não encontrado."
                )
            );

        String storedPath = switch (type) {

            case "image" ->
                student.getProfileImagePath();

            case "cv" ->
                student.getCvPath();

            case "enrollment-proof" ->
                student.getEnrollmentProofPath();

            default ->
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de ficheiro inválido."
                );
        };

        if (storedPath == null || storedPath.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "O documento não foi carregado."
            );
        }

        return fileStorageService.load(storedPath);
    }


    
    // =====================================
    // CONSULTAR DOCUMENTOS DA EMPRESA
    // =====================================

    @Transactional(readOnly = true)
    public Resource getCompanyFile(
            Jwt jwt,
            Long companyId,
            String type) {

        // Verificar que o utilizador é da Extensão
        getExtensionUser(jwt);

        // Consultar a empresa
        Company company = findCompany(companyId);

        // Seleccionar o documento solicitado
        String storedPath = switch (type) {

            case "logo" ->
                company.getLogoPath();

            case "registration-document" ->
                company.getRegistrationDocumentPath();

            case "nif-document" ->
                company.getNifDocumentPath();

            default ->
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de documento inválido."
                );
        };

        if (storedPath == null || storedPath.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "A empresa ainda não carregou este documento."
            );
        }

        return fileStorageService.load(storedPath);
    }

}
