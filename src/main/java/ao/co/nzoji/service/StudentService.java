package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.UpdateStudentProfileRequest;
import ao.co.nzoji.dto.response.StudentProfileResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.NotificationType;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.Student;
import ao.co.nzoji.model.User;
import ao.co.nzoji.model.ValidationHistory;
import ao.co.nzoji.repository.StudentRepository;
import ao.co.nzoji.repository.UserRepository;
import ao.co.nzoji.repository.ValidationRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.core.io.Resource;

@Service
public class StudentService {
    private final AcademicService academicService;

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final StudentProfileValidationService validationService;
    private final FileStorageService fileStorageService;
    private final ValidationRepository validationRepository;
    private final NotificationService notificationService;


    public StudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            StudentProfileValidationService validationService,
            FileStorageService fileStorageService,
            ValidationRepository validationRepository,
            NotificationService notificationService, AcademicService academicService) {

        this.studentRepository = studentRepository;
        this.academicService = academicService;
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.fileStorageService = fileStorageService;
        this.validationRepository = validationRepository;
        this.notificationService = notificationService;
    }

    // =====================================
    // IDENTIFICAR ESTUDANTE AUTENTICADO
    // =====================================

    private User getAuthenticatedStudent(Jwt jwt) {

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

        if (user.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Esta funcionalidade é exclusiva dos estudantes."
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
    // OBTER OU CRIAR PERFIL
    // =====================================

    private Student getOrCreateProfile(User user) {

        return studentRepository.findById(user.getId())
            .orElseGet(() -> {

                Student student = new Student();
                student.setUser(user);
                student.setStatus(ProfileStatus.INCOMPLETE);

                return studentRepository.save(student);
            });
    }

    // =====================================
    // CONSULTAR MEU PERFIL
    // =====================================

    @Transactional
    public StudentProfileResponse getMyProfile(Jwt jwt) {

        User user = getAuthenticatedStudent(jwt);

        Student student = getOrCreateProfile(user);

        return toResponse(student);
    }

    // =====================================
    // ACTUALIZAR MEU PERFIL
    // =====================================

    @Transactional
    public StudentProfileResponse updateMyProfile(
            Jwt jwt,
            UpdateStudentProfileRequest request) {

        User user = getAuthenticatedStudent(jwt);
        Student student = getOrCreateProfile(user);

        requireEditable(student);

        // Verificar número de estudante duplicado
        if (request.studentNumber() != null
                && !request.studentNumber().isBlank()) {

            studentRepository.findByStudentNumber(
                request.studentNumber().trim()
            ).ifPresent(existing -> {

                if (!existing.getId().equals(student.getId())) {
                    throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Este número de estudante já está registado."
                    );
                }
            });
        }

        // Dados pessoais
        student.setPhone(request.phone());
        student.setBirthDate(request.birthDate());
        student.setMunicipality(request.municipality());

        // Dados académicos
        student.setStudentNumber(
            trimOrNull(request.studentNumber())
        );
        academicService.assign(student, request.course());
        student.setAcademicYear(request.academicYear());
        student.setAcademicPeriod(
            trimOrNull(request.academicPeriod())
        );
        student.setStudyShift(trimOrNull(request.studyShift()));

        // Dados profissionais
        student.setSkills(trimOrNull(request.skills()));
        student.setAreasOfInterest(
            trimOrNull(request.areasOfInterest())
        );
        student.setAvailability(
            trimOrNull(request.availability())
        );
        student.setLinkedinUrl(
            trimOrNull(request.linkedinUrl())
        );
        student.setGithubUrl(
            trimOrNull(request.githubUrl())
        );

        // Após correcção, permite nova submissão
        if (student.getStatus()
                == ProfileStatus.CORRECTION_REQUIRED) {

            student.setStatus(ProfileStatus.INCOMPLETE);
        }

        Student saved = studentRepository.save(student);

        return toResponse(saved);
    }

    // =====================================
    // CARREGAR FOTOGRAFIA
    // =====================================

    @Transactional
    public StudentProfileResponse uploadProfileImage(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedStudent(jwt);
        Student student = getOrCreateProfile(user);

        requireDocumentsEditable(student);

        String imagePath = fileStorageService.saveImage(
            file,
            "student-images"
        );

        student.setProfileImagePath(imagePath);

        resetCorrectionStatus(student);

        return toResponse(studentRepository.save(student));
    }

    // =====================================
    // CARREGAR CURRICULUM VITAE
    // =====================================

    @Transactional
    public StudentProfileResponse uploadCv(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedStudent(jwt);
        Student student = getOrCreateProfile(user);

        requireDocumentsEditable(student);

        String cvPath = fileStorageService.savePdf(
            file,
            "student-cvs"
        );

        student.setCvPath(cvPath);

        resetCorrectionStatus(student);

        return toResponse(studentRepository.save(student));
    }

    // =====================================
    // CARREGAR COMPROVATIVO ACADÉMICO
    // =====================================

    @Transactional
    public StudentProfileResponse uploadEnrollmentProof(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedStudent(jwt);
        Student student = getOrCreateProfile(user);

        requireDocumentsEditable(student);

        String path = fileStorageService.savePdf(
            file,
            "student-documents"
        );

        student.setEnrollmentProofPath(path);

        resetCorrectionStatus(student);

        return toResponse(studentRepository.save(student));
    }

    // =====================================
    // SUBMETER PERFIL À EXTENSÃO
    // =====================================



    
    @Transactional
    public StudentProfileResponse submitForReview(Jwt jwt) {

        User user = getAuthenticatedStudent(jwt);
        Student student = getOrCreateProfile(user);

        requireEditable(student);

        // Verificar se o perfil está completo
        List<String> missingFields =
            validationService.getMissingFields(student);

        if (!missingFields.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Perfil incompleto. Campos em falta: "
                    + String.join(", ", missingFields)
            );
        }

        ProfileStatus previousStatus = student.getStatus();

        // Submeter à Extensão
        student.setStatus(ProfileStatus.PENDING_REVIEW);
        student.setSubmittedAt(LocalDateTime.now());

        student.setRejectionReason(null);
        student.setReviewedAt(null);
        student.setReviewedBy(null);

        Student saved = studentRepository.save(student);

        // Guardar histórico
        ValidationHistory history = new ValidationHistory();

        history.setStudent(saved);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(ProfileStatus.PENDING_REVIEW);
        history.setReason(null);
        history.setReviewedBy(null);

        validationRepository.save(history);

        // Notificar todos os utilizadores activos da Extensão
        notificationService.notifyRole(
            Role.EXTENSION,
            NotificationType.PROFILE_SUBMITTED,
            "Novo perfil de estudante",
            "O estudante " + user.getName()
                + " submeteu o perfil para validação.",
            "/extension/students/" + saved.getId()
        );

        return toResponse(saved);
    }



    // =====================================
    // VERIFICAR PERMISSÃO DE EDIÇÃO
    // =====================================

    private void requireDocumentsEditable(Student student) {
        if (student.getStatus() != ProfileStatus.APPROVED) {
            requireEditable(student);
        }
    }

    private void requireEditable(Student student) {

        ProfileStatus status = student.getStatus();

        if (status != ProfileStatus.INCOMPLETE
                && status != ProfileStatus.CORRECTION_REQUIRED) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Não é possível editar este perfil no estado "
                    + status + "."
            );
        }
    }

    // =====================================
    // REINICIAR ESTADO APÓS CORRECÇÃO
    // =====================================

    private void resetCorrectionStatus(Student student) {

        if (student.getStatus()
                == ProfileStatus.CORRECTION_REQUIRED) {

            student.setStatus(ProfileStatus.INCOMPLETE);
        }
    }

    // =====================================
    // CONVERTER ENTIDADE EM RESPOSTA
    // =====================================

    private StudentProfileResponse toResponse(Student student) {

        User user = student.getUser();

        return new StudentProfileResponse(
            student.getId(),
            user.getName(),
            user.getEmail(),

            student.getProfileImagePath(),
            student.getPhone(),
            student.getBirthDate(),
            student.getMunicipality(),

            student.getStudentNumber(),
            student.getCourse(),
            student.getDepartment(),
            student.getAcademicYear(),
            student.getAcademicPeriod(),
            student.getStudyShift(),

            student.getSkills(),
            student.getAreasOfInterest(),
            student.getAvailability(),
            student.getLinkedinUrl(),
            student.getGithubUrl(),

            hasFile(student.getCvPath()),
            hasFile(student.getEnrollmentProofPath()),
            hasFile(student.getAdditionalDocumentPath()),

            student.getStatus(),
            student.getRejectionReason(),

            student.getSubmittedAt(),
            student.getReviewedAt(),

            student.isReapplicationAuthorized(),

            student.getCreatedAt(),
            student.getUpdatedAt()
        );
    }

    private boolean hasFile(String path) {
        return path != null && !path.isBlank();
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }


    public Resource getMyFile(Jwt jwt, String type) {

        User user = userRepository
                .findByEmail(jwt.getSubject())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizador não encontrado."
                    )
                );

        Student student = studentRepository
                .findById(user.getId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil do estudante não encontrado."
                    )
                );

        String storedPath;

        switch (type) {
            case "image":
                storedPath = student.getProfileImagePath();
                break;

            case "cv":
                storedPath = student.getCvPath();
                break;

            case "enrollment-proof":
                storedPath = student.getEnrollmentProofPath();
                break;

            default:
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de ficheiro inválido."
                );
        }

        if (storedPath == null || storedPath.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "O ficheiro ainda não foi carregado."
            );
        }

        return fileStorageService.load(storedPath);
    }

}
