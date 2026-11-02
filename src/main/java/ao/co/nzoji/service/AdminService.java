
package ao.co.nzoji.service;

import java.security.SecureRandom;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.core.io.Resource;

import ao.co.nzoji.dto.request.CreateInternalUserRequest;
import ao.co.nzoji.dto.request.UpdateAdminRequest;
import ao.co.nzoji.dto.response.AdminResponse;
import ao.co.nzoji.dto.response.UserResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Admin;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.AdminRepository;
import ao.co.nzoji.repository.UserRepository;

@Service
public class AdminService {

    @Value("${nzoji.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private static final String PASSWORD_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ"
          + "abcdefghijkmnopqrstuvwxyz"
          + "23456789"
          + "!@#$%&*";

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final FileStorageService fileStorageService;

    public AdminService(
            UserRepository userRepository,
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            FileStorageService fileStorageService) {

        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.fileStorageService = fileStorageService;
    }

    // =====================================
    // CRIAÇÃO DE CONTAS INTERNAS
    // =====================================

    @Transactional
    public UserResponse createAdmin(
            CreateInternalUserRequest request) {

        return createInternalUser(request, Role.ADMIN);
    }

    @Transactional
    public UserResponse createExtension(
            CreateInternalUserRequest request) {

        return createInternalUser(request, Role.EXTENSION);
    }

    private UserResponse createInternalUser(
            CreateInternalUserRequest request,
            Role role) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe uma conta com este e-mail."
            );
        }

        String temporaryPassword =
                generateTemporaryPassword();

        User user = new User();

        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(temporaryPassword)
        );

        user.setRole(role);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);
        user.setMustChangePassword(true);

        User savedUser = userRepository.saveAndFlush(user);

        // Criar automaticamente o perfil do Administrador
        if (role == Role.ADMIN) {
            Admin admin = new Admin();
            admin.setUser(savedUser);

            adminRepository.saveAndFlush(admin);
        }

        // Quando implementarmos Extension,
        // criaremos aqui o perfil correspondente.

        String profileName = role == Role.ADMIN
                ? "Administrador"
                : "Extensão";

        String emailBody = """
                Olá, %s!

                Foi criada uma conta para ti na
                plataforma Nzoji.

                Perfil: %s

                Dados de acesso:

                E-mail: %s
                Palavra-passe temporária: %s

                Acede à plataforma:
                %s/login

                Por motivos de segurança, será
                obrigatório alterar a palavra-passe
                no primeiro início de sessão.

                Não partilhes estas credenciais.

                Equipa Nzoji
                """.formatted(
                    savedUser.getName(),
                    profileName,
                    savedUser.getEmail(),
                    temporaryPassword,
                    frontendUrl
                );

        emailService.sendEmail(
                savedUser.getEmail(),
                "Nzoji - Credenciais de acesso",
                emailBody
        );

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                savedUser.getAccountStatus().name(),
                savedUser.isEmailVerified()
        );
    }

    // =====================================
    // CONSULTAR O PRÓPRIO PERFIL
    // =====================================

    @Transactional(readOnly = true)
    public AdminResponse getMyProfile(Jwt jwt) {

        User user = getAuthenticatedAdmin(jwt);

        Admin admin = adminRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil do Administrador não encontrado."
                ));

        return toAdminResponse(admin);
    }

    // =====================================
    // ACTUALIZAR O PRÓPRIO PERFIL
    // =====================================

    
    @Transactional
    public AdminResponse updateMyProfile(
            Jwt jwt,
            UpdateAdminRequest request) {

        User user = getAuthenticatedAdmin(jwt);

        Admin admin = adminRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil do Administrador não encontrado."
                ));

        // Actualizar dados da tabela users
        user.setName(request.name().trim());

        // Actualizar dados da tabela admins
        admin.setPhone(normalize(request.phone()));
        admin.setJobTitle(normalize(request.jobTitle()));
        admin.setDepartment(normalize(request.department()));

        userRepository.save(user);

        Admin savedAdmin = adminRepository.saveAndFlush(admin);

        return toAdminResponse(savedAdmin);
    }


    // =====================================
    // IDENTIFICAR ADMIN AUTENTICADO
    // =====================================

    private User getAuthenticatedAdmin(Jwt jwt) {

        String email = jwt.getSubject();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizador não encontrado."
                ));

        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acesso reservado ao Administrador."
            );
        }

        return user;
    }

    // =====================================
    // CONVERTER ENTIDADE PARA RESPONSE
    // =====================================

    private AdminResponse toAdminResponse(Admin admin) {

        User user = admin.getUser();

        return new AdminResponse(
                admin.getId(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getAccountStatus().name(),
                admin.getPhone(),
                admin.getProfilePhotoUrl(),
                admin.getJobTitle(),
                admin.getDepartment(),
                admin.getCreatedAt(),
                admin.getUpdatedAt()
        );
    }

    // =====================================
    // MÉTODOS AUXILIARES
    // =====================================

    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private String generateTemporaryPassword() {

        StringBuilder password = new StringBuilder();

        for (int i = 0; i < 16; i++) {

            int index = SECURE_RANDOM.nextInt(
                    PASSWORD_CHARACTERS.length()
            );

            password.append(
                    PASSWORD_CHARACTERS.charAt(index)
            );
        }

        return password.toString();
    }


    // =====================================
    // CARREGAR OU SUBSTITUIR FOTOGRAFIA
    // =====================================

    @Transactional
    public AdminResponse uploadMyPhoto(
            Jwt jwt,
            MultipartFile file) {

        User user = getAuthenticatedAdmin(jwt);

        Admin admin = adminRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil do Administrador não encontrado."
                ));

        String previousPhoto = admin.getProfilePhotoUrl();

        String newPhoto = fileStorageService.saveImage(
                file,
                "admins"
        );

        admin.setProfilePhotoUrl(newPhoto);

        Admin savedAdmin = adminRepository.saveAndFlush(admin);

        // A limpeza do ficheiro anterior será efectuada
        // após a confirmação da transacção.

        return toAdminResponse(savedAdmin);
    }

    // =====================================
    // REMOVER FOTOGRAFIA
    // =====================================

    @Transactional
    public AdminResponse deleteMyPhoto(Jwt jwt) {

        User user = getAuthenticatedAdmin(jwt);

        Admin admin = adminRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Perfil do Administrador não encontrado."
                ));

        admin.setProfilePhotoUrl(null);

        Admin savedAdmin = adminRepository.saveAndFlush(admin);

        // A eliminação física do ficheiro será efectuada
        // após a confirmação da transacção.

        return toAdminResponse(savedAdmin);
    }

    // =====================================
// CONSULTAR A MINHA FOTOGRAFIA
// =====================================

@Transactional(readOnly = true)
public ResponseEntity<Resource> getMyPhoto(Jwt jwt) {

    User user = getAuthenticatedAdmin(jwt);

    Admin admin = adminRepository
            .findByUserId(user.getId())
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Perfil do Administrador não encontrado."
            ));

    String photoPath = admin.getProfilePhotoUrl();

    if (photoPath == null || photoPath.isBlank()) {
        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "O Administrador não possui fotografia."
        );
    }

    Resource photo = fileStorageService.load(photoPath);

    String contentType;

    String extension = photoPath.toLowerCase(Locale.ROOT);

    if (extension.endsWith(".png")) {
        contentType = "image/png";
    } else if (extension.endsWith(".webp")) {
        contentType = "image/webp";
    } else {
        contentType = "image/jpeg";
    }

    return ResponseEntity.ok()
            .header("Content-Type", contentType)
            .cacheControl(CacheControl.noStore())
            .body(photo);
}
}
