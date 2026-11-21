package ao.co.nzoji.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import ao.co.nzoji.model.InternshipStatus;

public record InternshipResponse(
   
    Long id,

    Long applicationId,

    Long studentId,
    String studentName,

    Long companyId,
    String companyName,

    Long jobId,
    String jobTitle,

    InternshipStatus status,

    LocalDate expectedStartDate,
    LocalDate startDate,
    LocalDate expectedEndDate,
    LocalDate endDate,

    String internshipSupervisor,
    String supervisorContact,
    String internshipLocation,
    String activitiesDescription,

    LocalDateTime formalizedAt,
    String formalizedByName,

    String cancellationReason,
    LocalDateTime cancelledAt,

    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

}
