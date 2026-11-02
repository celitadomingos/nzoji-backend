package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;
import java.time.LocalDateTime;

public record StudentValidationResponse(

    Long studentId,
    String name,
    String email,

    String studentNumber,
    String course,
    String department,
    Integer academicYear,
    String academicPeriod,

    String phone,
    String skills,
    String areasOfInterest,

    boolean hasProfileImage,
    boolean hasCv,
    boolean hasEnrollmentProof,

    ProfileStatus status,
    String rejectionReason,

    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,

    Long reviewedById,
    String reviewedByName

) {}
