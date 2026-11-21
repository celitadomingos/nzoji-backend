package ao.co.nzoji.dto.response;

public record UserResponse(
    Long id,
    String name,
    String email,
    String role,
    String accountStatus,
    boolean emailVerified
    
) {}
