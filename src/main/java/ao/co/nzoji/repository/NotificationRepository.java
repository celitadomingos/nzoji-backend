
package ao.co.nzoji.repository;

import ao.co.nzoji.model.Notification;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification>
        findByRecipientIdOrderByCreatedAtDescIdDesc(
            Long recipientId
        );

    Optional<Notification> findByIdAndRecipientId(
        Long id,
        Long recipientId
    );

    long countByRecipientIdAndReadFalse(
        Long recipientId
    );

    @Modifying
    @Query("""
        UPDATE Notification n
        SET n.read = true,
            n.readAt = CURRENT_TIMESTAMP
        WHERE n.recipient.id = :recipientId
          AND n.read = false
    """)
    int markAllAsRead(
        @Param("recipientId") Long recipientId
    );

    
}
