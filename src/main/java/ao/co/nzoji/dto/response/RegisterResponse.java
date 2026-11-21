package ao.co.nzoji.dto.response;

public record RegisterResponse(
    String message,
    Long userId,
    String name,
    String email,
    String role,
    boolean emailVerified
) {

}
