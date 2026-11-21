package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record UpdateJobRequest(

    @Size(max = 200)
    String title,

    @Size(max = 3000)
    String description,

    @Size(max = 2000)
    String responsibilities,

    @Size(max = 1000)
    String benefits,

    @Size(max = 150)
    String area,

    @Size(max = 3000)
    String mandatoryRequirements,

    @Size(max = 3000)
    String preferredRequirements,

    @Size(max = 1000)
    String eligibleCourses,

    @Min(1)
    @Max(7)
    Integer minimumAcademicYear,

    @Size(max = 100)
    String province,

    @Size(max = 100)
    String municipality,

    @Size(max = 255)
    String location,

    @Pattern(regexp = "PRESENTIAL|REMOTE|HYBRID")
    String workMode,

    @Pattern(regexp = "FULL_TIME|PART_TIME")
    String scheduleType,

    @Min(1)
    Integer positions,

    @Min(1)
    Integer durationMonths,

    Boolean paid,

    LocalDate expectedStartDate,

    LocalDate applicationDeadline

) {}
