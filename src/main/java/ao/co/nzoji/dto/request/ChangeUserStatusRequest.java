package ao.co.nzoji.dto.request;

import ao.co.nzoji.model.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeUserStatusRequest(
    @NotNull AccountStatus status
) {

}
