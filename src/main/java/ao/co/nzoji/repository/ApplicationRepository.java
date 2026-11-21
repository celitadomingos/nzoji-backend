package ao.co.nzoji.repository;

import ao.co.nzoji.model.Application;
import ao.co.nzoji.model.ApplicationStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository
        extends JpaRepository<Application, Long> {

    // Candidaturas do estudante autenticado
    List<Application> findByStudentIdOrderBySubmittedAtDesc(
        Long studentId
    );

    // Consultar candidatura do próprio estudante
    Optional<Application> findByIdAndStudentId(
        Long applicationId,
        Long studentId
    );

    // Candidaturas recebidas numa vaga
    List<Application> findByJobIdOrderBySubmittedAtDesc(
        Long jobId
    );

    // Candidaturas recebidas por uma empresa
    List<Application> findByJobCompanyIdOrderBySubmittedAtDesc(
        Long companyId
    );

    // Consultar candidatura pertencente a uma empresa
    Optional<Application> findByIdAndJobCompanyId(
        Long applicationId,
        Long companyId
    );

    // Impedir candidatura duplicada
    boolean existsByStudentIdAndJobId(
        Long studentId,
        Long jobId
    );

    // Verificar candidaturas por estado
    boolean existsByStudentIdAndStatusIn(
        Long studentId,
        Collection<ApplicationStatus> statuses
    );

    // Indicadores
    long countByJobId(Long jobId);

    long countByJobIdAndStatus(
        Long jobId,
        ApplicationStatus status
    );

    long countByStatus(ApplicationStatus status);

    // Verificar se o estudante já foi aceite
    boolean existsByStudentIdAndStatus(
        Long studentId,
        ApplicationStatus status
);
}
