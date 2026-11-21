
package ao.co.nzoji.controller;

import ao.co.nzoji.dto.response.NotificationResponse;
import ao.co.nzoji.service.NotificationService;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // =====================================
    // CONSULTAR AS MINHAS NOTIFICAÇÕES
    // =====================================

    @GetMapping
    public List<NotificationResponse> getMyNotifications(
            @AuthenticationPrincipal Jwt jwt) {

        return notificationService.getMyNotifications(jwt);
    }

    // =====================================
    // CONTAR NOTIFICAÇÕES NÃO LIDAS
    // =====================================

    @GetMapping("/unread-count")
    public Map<String, Long> countUnread(
            @AuthenticationPrincipal Jwt jwt) {

        long count = notificationService.countUnread(jwt);

        return Map.of("unreadCount", count);
    }

    // =====================================
    // MARCAR UMA NOTIFICAÇÃO COMO LIDA
    // =====================================

    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return notificationService.markAsRead(jwt, id);
    }

    // =====================================
    // MARCAR TODAS COMO LIDAS
    // =====================================

    @PatchMapping("/read-all")
    public Map<String, Integer> markAllAsRead(
            @AuthenticationPrincipal Jwt jwt) {

        int updated = notificationService.markAllAsRead(jwt);

        return Map.of("updatedCount", updated);
    }

    
}
