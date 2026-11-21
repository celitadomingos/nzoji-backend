
package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;

import java.time.LocalDateTime;

public record ValidationHistoryResponse(

    Long id,
    Long studentId,

    ProfileStatus previousStatus,
    ProfileStatus newStatus,

    String reason,

    Long reviewedById,
    String reviewedByName,

    LocalDateTime createdAt

) {}
