package ao.co.nzoji.dto.response;

import java.time.LocalDateTime;

import ao.co.nzoji.model.JobStatus;

public record JobValidationHistoryResponse(
    Long id,
    Long jobId,
    JobStatus previousStatus,
    JobStatus newStatus,
    String reason,
    Long reviewedById,
    String reviewedByName,
    LocalDateTime createdAt
)
{

}
