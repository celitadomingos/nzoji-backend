package ao.co.nzoji.dto.response;

import java.time.LocalDateTime;

import ao.co.nzoji.model.ApplicationStatus;

public record ApplicationStatusHistoryResponse(
    Long id,
    Long applicationId,

    ApplicationStatus previousStatus,
    ApplicationStatus newStatus,

    String observation,

    LocalDateTime createdAt
) {

}
