package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;
import java.time.LocalDateTime;

public record CompanyValidationHistoryResponse(
    Long id,
    Long companyId,
    ProfileStatus previousStatus,
    ProfileStatus newStatus,
    String reason,
    Long reviewedById,
    String reviewedByName,
    LocalDateTime createdAt
) {}
