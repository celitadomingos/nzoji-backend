package ao.co.nzoji.model;

public enum InternshipStatus {

    // Estudante seleccionado, documentação
    // tratada fora do Nzoji
    PENDING_FORMALIZATION,

    // Formalização confirmada, estágio
    // ainda não iniciado
    READY_TO_START,

    // Estágio em curso
    ACTIVE,

    // Estágio concluído
    COMPLETED,

    // Estágio cancelado
    CANCELLED
}
