package ao.co.nzoji.repository;

import ao.co.nzoji.model.Internship;
import ao.co.nzoji.model.InternshipStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InternshipRepository extends JpaRepository<Internship, Long> {

    // Consultar estágio pela candidatura
    Optional<Internship> findByApplicationId(
        Long applicationId
    );

    // Impedir registos duplicados
    boolean existsByApplicationId(
        Long applicationId
    );

    // Estágios de um estudante
    List<Internship> findByApplicationStudentIdOrderByCreatedAtDesc(
        Long studentId
    );

    // Estágios de uma empresa
    List<Internship> findByApplicationJobCompanyIdOrderByCreatedAtDesc(
        Long companyId
    );

    // Estágios por estado
    List<Internship> findByStatusOrderByCreatedAtDesc(
        InternshipStatus status
    );

    // Indicadores
    long countByStatus(InternshipStatus status);

    // Verificar se o estudante possui estágio
    // pendente, formalizado ou em curso
    boolean existsByApplicationStudentIdAndStatusIn(
        Long studentId,
        Collection<InternshipStatus> statuses
    );

    List<Internship> findByApplicationStudentUserIdOrderByCreatedAtDesc(
    Long userId
);

}
