package ao.co.nzoji.dto.response;

import java.time.Instant;

public record AdminResponse(
    Long id,
    Long userId,
    String name,
    String email,
    String role,
    String accountStatus,
    String phone,
    String profilePhotoUrl,
    String jobTitle,
    String department,
    Instant createdAt,
    Instant updatedAt
) {

}
