package ao.co.nzoji.model;

public enum ApplicationStatus {

    SUBMITTED,            // Candidatura submetida
    UNDER_REVIEW,         // Em análise pela empresa
    SHORTLISTED,          // Pré-seleccionada
    INTERVIEW_SCHEDULED,  // Entrevista agendada
    INTERVIEW_COMPLETED,  // Entrevista realizada
    ACCEPTED,             // Aceite pela empresa
    REJECTED,             // Rejeitada
    WITHDRAWN,            // Retirada pelo estudante
    CANCELLED             // Cancelada administrativamente
}
