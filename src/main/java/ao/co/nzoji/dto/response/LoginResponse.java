package ao.co.nzoji.dto.response;

public record LoginResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    Long userId,
    String name,
    String email,
    String role,
    boolean mustChangePassword
) {}
