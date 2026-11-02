
package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;
import java.time.LocalDateTime;

public record CompanyValidationResponse(
    Long companyId,
    String name,
    String email,

    String legalName,
    String tradeName,
    String nif,
    String businessSector,
    String companySize,
    String description,

    String province,
    String municipality,
    String address,
    String phone,
    String website,
    String contactEmail,

    String representativeName,
    String representativePosition,
    String representativePhone,

    boolean hasLogo,
    boolean hasRegistrationDocument,
    boolean hasNifDocument,

    ProfileStatus status,
    String rejectionReason,
    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,

    Long reviewedById,
    String reviewedByName
) {}
