
package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.NotificationType;
import java.time.LocalDateTime;

public record NotificationResponse(
    Long id,
    NotificationType type,
    String title,
    String message,
    String targetUrl,
    boolean read,
    LocalDateTime createdAt,
    LocalDateTime readAt
) {}
