package ao.co.nzoji.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

public record InternshipDecisionRequest(
    LocalDate date,

    @Size(max = 1000)
    String reason
) {

}
