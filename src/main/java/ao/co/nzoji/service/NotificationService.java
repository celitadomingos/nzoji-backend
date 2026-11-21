package ao.co.nzoji.service;

import ao.co.nzoji.dto.response.NotificationResponse;
import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Notification;
import ao.co.nzoji.model.NotificationType;
import ao.co.nzoji.model.Role;
import ao.co.nzoji.model.User;
import ao.co.nzoji.repository.NotificationRepository;
import ao.co.nzoji.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // =====================================
    // IDENTIFICAR UTILIZADOR AUTENTICADO
    // =====================================

    private User getAuthenticatedUser(Jwt jwt) {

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

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Conta bloqueada."
            );
        }

        return user;
    }

    // =====================================
    // CRIAR NOTIFICAÇÃO
    // Método interno utilizado por outros serviços
    // =====================================

    @Transactional
    public Notification create(
            User recipient,
            NotificationType type,
            String title,
            String message,
            String targetUrl) {

        if (recipient == null || recipient.getId() == null) {
            throw new IllegalArgumentException(
                "Destinatário inválido."
            );
        }

        if (type == null) {
            throw new IllegalArgumentException(
                "Tipo de notificação obrigatório."
            );
        }

        if (title == null || title.isBlank()
                || message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                "Título e mensagem são obrigatórios."
            );
        }

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setTargetUrl(targetUrl);
        notification.setRead(false);

        return notificationRepository.save(notification);
    }

    // =====================================
    // NOTIFICAR TODOS OS UTILIZADORES
    // ACTIVOS DE UM DETERMINADO PERFIL
    // =====================================

    @Transactional
    public void notifyRole(
            Role role,
            NotificationType type,
            String title,
            String message,
            String targetUrl) {

        List<User> recipients =
            userRepository.findByRole(role);

        for (User recipient : recipients) {

            if (recipient.getAccountStatus()
                    == AccountStatus.ACTIVE) {

                create(
                    recipient,
                    type,
                    title,
                    message,
                    targetUrl
                );
            }
        }
    }

    // =====================================
    // CONSULTAR AS MINHAS NOTIFICAÇÕES
    // =====================================

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(
            Jwt jwt) {

        User user = getAuthenticatedUser(jwt);

        return notificationRepository
            .findByRecipientIdOrderByCreatedAtDescIdDesc(
                user.getId()
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // =====================================
    // CONTAR NOTIFICAÇÕES NÃO LIDAS
    // =====================================

    @Transactional(readOnly = true)
    public long countUnread(Jwt jwt) {

        User user = getAuthenticatedUser(jwt);

        return notificationRepository
            .countByRecipientIdAndReadFalse(user.getId());
    }

    // =====================================
    // MARCAR NOTIFICAÇÃO COMO LIDA
    // =====================================

    @Transactional
    public NotificationResponse markAsRead(
            Jwt jwt,
            Long notificationId) {

        User user = getAuthenticatedUser(jwt);

        Notification notification = notificationRepository
            .findByIdAndRecipientId(
                notificationId,
                user.getId()
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Notificação não encontrada."
            ));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
        }

        return toResponse(
            notificationRepository.save(notification)
        );
    }

    // =====================================
    // MARCAR TODAS COMO LIDAS
    // =====================================

    @Transactional
    public int markAllAsRead(Jwt jwt) {

        User user = getAuthenticatedUser(jwt);

        return notificationRepository
            .markAllAsRead(user.getId());
    }

    // =====================================
    // CONVERTER ENTIDADE EM DTO
    // =====================================

    private NotificationResponse toResponse(
            Notification notification) {

        return new NotificationResponse(
            notification.getId(),
            notification.getType(),
            notification.getTitle(),
            notification.getMessage(),
            notification.getTargetUrl(),
            notification.isRead(),
            notification.getCreatedAt(),
            notification.getReadAt()
        );
    }

    
}
