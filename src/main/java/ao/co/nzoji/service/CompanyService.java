package ao.co.nzoji.service;

import ao.co.nzoji.dto.request.UpdateCompanyProfileRequest;
import ao.co.nzoji.dto.response.CompanyProfileResponse;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Company;
import ao.co.nzoji.model.CompanyValidationHistory;
import ao.co.nzoji.model.NotificationType;
import ao.co.nzoji.model.ProfileStatus;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;

import ao.co.nzoji.repository.CompanyRepository;
import ao.co.nzoji.repository.CompanyValidationHistoryRepository;
import ao.co.nzoji.repository.UserRepository;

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
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final CompanyProfileValidationService validationService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final CompanyValidationHistoryRepository companyHistoryRepository;

    public CompanyService(
            CompanyRepository companyRepository,
            UserRepository userRepository,
            CompanyProfileValidationService validationService,
            FileStorageService fileStorageService,
            NotificationService notificationService,
            CompanyValidationHistoryRepository companyHistoryRepository) {

        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.validationService = validationService;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.companyHistoryRepository = companyHistoryRepository;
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
    // OBTER OU CRIAR PERFIL DA EMPRESA
    // =====================================

    private Company getOrCreateProfile(User user) {

        return companyRepository.findById(user.getId())
            .orElseGet(() -> {

                Company company = new Company();
                company.setUser(user);
                company.setStatus(ProfileStatus.INCOMPLETE);

                return companyRepository.save(company);
            });
    }

    // =====================================
    // CONSULTAR PERFIL
    // =====================================

    @Transactional
    public CompanyProfileResponse getMyProfile(Jwt jwt) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        return toResponse(company);
    }

    // =====================================
    // ACTUALIZAR PERFIL
    // =====================================

    @Transactional
    public CompanyProfileResponse updateMyProfile(
            Jwt jwt,
            UpdateCompanyProfileRequest request) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        requireEditable(company);

        String nif = trimOrNull(request.nif());

        // Impedir NIF duplicado
        if (nif != null) {

            companyRepository.findByNif(nif)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(company.getId())) {
                        throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Este NIF já está registado."
                        );
                    }
                });
        }

        company.setLegalName(trimOrNull(request.legalName()));
        company.setTradeName(trimOrNull(request.tradeName()));
        company.setNif(nif);
        company.setBusinessSector(trimOrNull(request.businessSector()));
        company.setCompanySize(trimOrNull(request.companySize()));
        company.setDescription(trimOrNull(request.description()));

        company.setProvince(trimOrNull(request.province()));
        company.setMunicipality(trimOrNull(request.municipality()));
        company.setAddress(trimOrNull(request.address()));

        company.setPhone(trimOrNull(request.phone()));
        company.setWebsite(trimOrNull(request.website()));
        company.setContactEmail(trimOrNull(request.contactEmail()));

        company.setRepresentativeName(
            trimOrNull(request.representativeName())
        );
        company.setRepresentativePosition(
            trimOrNull(request.representativePosition())
        );
        company.setRepresentativePhone(
            trimOrNull(request.representativePhone())
        );

        resetCorrectionStatus(company);

        return toResponse(companyRepository.save(company));
    }

    // =====================================
    // CARREGAR LOGÓTIPO
    // =====================================

    @Transactional
    public CompanyProfileResponse uploadLogo(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        requireDocumentsEditable(company);

        String path = fileStorageService.saveImage(
            file,
            "company-logos"
        );

        company.setLogoPath(path);
        resetCorrectionStatus(company);

        return toResponse(companyRepository.save(company));
    }

    // =====================================
    // CARREGAR DOCUMENTO DE REGISTO
    // =====================================

    @Transactional
    public CompanyProfileResponse uploadRegistrationDocument(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        requireDocumentsEditable(company);

        String path = fileStorageService.savePdf(
            file,
            "company-documents"
        );

        company.setRegistrationDocumentPath(path);
        resetCorrectionStatus(company);

        return toResponse(companyRepository.save(company));
    }

    // =====================================
    // CARREGAR DOCUMENTO FISCAL
    // =====================================

    @Transactional
    public CompanyProfileResponse uploadNifDocument(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        requireDocumentsEditable(company);

        String path = fileStorageService.savePdf(
            file,
            "company-documents"
        );

        company.setNifDocumentPath(path);
        resetCorrectionStatus(company);

        return toResponse(companyRepository.save(company));
    }

    // =====================================
    // SUBMETER PERFIL À EXTENSÃO
    // =====================================

    
    @Transactional
    public CompanyProfileResponse submitForReview(Jwt jwt) {

        User user = getAuthenticatedCompany(jwt);
        Company company = getOrCreateProfile(user);

        requireEditable(company);

        List<String> missingFields =
            validationService.getMissingFields(company);

        if (!missingFields.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Perfil incompleto. Campos em falta: "
                    + String.join(", ", missingFields)
            );
        }

        ProfileStatus previousStatus = company.getStatus();

        company.setStatus(ProfileStatus.PENDING_REVIEW);
        company.setSubmittedAt(LocalDateTime.now());

        company.setRejectionReason(null);
        company.setReviewedAt(null);
        company.setReviewedBy(null);

        Company saved = companyRepository.save(company);

        // Guardar histórico da submissão
        CompanyValidationHistory history =
            new CompanyValidationHistory();

        history.setCompany(saved);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(ProfileStatus.PENDING_REVIEW);
        history.setReason(null);
        history.setReviewedBy(null);

        companyHistoryRepository.save(history);

        // Notificar a Extensão
        notificationService.notifyRole(
            Role.EXTENSION,
            NotificationType.COMPANY_SUBMITTED,
            "Nova empresa para validação",
            "A empresa " + user.getName()
                + " submeteu o perfil para aprovação.",
            "/extension/companies/" + saved.getId()
        );

        return toResponse(saved);
    }


    // =====================================
    // VERIFICAR PERMISSÃO DE EDIÇÃO
    // =====================================

    private void requireDocumentsEditable(Company company) {
        if (company.getStatus() != ProfileStatus.APPROVED) {
            requireEditable(company);
        }
    }

    private void requireEditable(Company company) {

        ProfileStatus status = company.getStatus();

        if (status != ProfileStatus.INCOMPLETE
                && status != ProfileStatus.CORRECTION_REQUIRED) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Não é possível editar o perfil no estado "
                    + status + "."
            );
        }
    }

    // =====================================
    // REINICIAR ESTADO APÓS CORRECÇÕES
    // =====================================

    private void resetCorrectionStatus(Company company) {

        if (company.getStatus()
                == ProfileStatus.CORRECTION_REQUIRED) {

            company.setStatus(ProfileStatus.INCOMPLETE);
        }
    }

    // =====================================
    // CONVERTER ENTIDADE EM DTO
    // =====================================

    private CompanyProfileResponse toResponse(Company company) {

        User user = company.getUser();

        return new CompanyProfileResponse(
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

            company.getLogoPath(),
            hasFile(company.getRegistrationDocumentPath()),
            hasFile(company.getNifDocumentPath()),

            company.getStatus(),
            company.getRejectionReason(),
            company.getSubmittedAt(),
            company.getReviewedAt(),

            company.getCreatedAt(),
            company.getUpdatedAt()
        );
    }

    private boolean hasFile(String path) {
        return path != null && !path.isBlank();
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank()
            ? null
            : value.trim();
    }


    // =====================================
    // CONSULTAR LOGÓTIPO
    // =====================================

    @Transactional(readOnly = true)
    public Resource getMyLogo(Jwt jwt) {

        Company company = findMyCompany(jwt);

        String path = company.getLogoPath();

        return loadCompanyDocument(
            path,
            "Logótipo não encontrado."
        );
    }

    // =====================================
    // CONSULTAR CERTIDÃO COMERCIAL
    // =====================================

    @Transactional(readOnly = true)
    public Resource getMyRegistrationDocument(Jwt jwt) {

        Company company = findMyCompany(jwt);

        String path = company.getRegistrationDocumentPath();

        return loadCompanyDocument(
            path,
            "Certidão comercial não encontrada."
        );
    }

    // =====================================
    // CONSULTAR DOCUMENTO DE NIF
    // =====================================

    @Transactional(readOnly = true)
    public Resource getMyNifDocument(Jwt jwt) {

        Company company = findMyCompany(jwt);

        String path = company.getNifDocumentPath();

        return loadCompanyDocument(
            path,
            "Documento de NIF não encontrado."
        );
    }

    // =====================================
    // OBTER A EMPRESA AUTENTICADA
    // =====================================

    private Company findMyCompany(Jwt jwt) {

        User user = getAuthenticatedCompany(jwt);

        return companyRepository.findById(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Perfil da empresa não encontrado."
            ));
    }

    // =====================================
    // CARREGAR DOCUMENTO GUARDADO
    // =====================================

    private Resource loadCompanyDocument(
            String storedPath,
            String notFoundMessage) {

        if (storedPath == null || storedPath.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                notFoundMessage
            );
        }

        return fileStorageService.load(storedPath);
    }

}
