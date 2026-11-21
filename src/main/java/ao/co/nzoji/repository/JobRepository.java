package ao.co.nzoji.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ao.co.nzoji.model.AccountStatus;
import ao.co.nzoji.model.Job;
import ao.co.nzoji.model.JobStatus;
import ao.co.nzoji.model.ProfileStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<Job, Long> {

    // Vagas pertencentes a uma empresa
    List<Job> findByCompanyIdOrderByCreatedAtDesc(
        Long companyId
    );

    // Consultar uma vaga da empresa
    Optional<Job> findByIdAndCompanyId(
        Long id,
        Long companyId
    );

    // Consultar vagas por estado
    List<Job> findByStatusOrderByCreatedAtDesc(
        JobStatus status
    );

    // Contar vagas por estado
    long countByStatus(JobStatus status);

    // Contar vagas de uma empresa
    long countByCompanyId(Long companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Job j WHERE j.id = :id")
    Optional<Job> findByIdForUpdate(@Param("id") Long id);


    @Query("""
        SELECT j
        FROM Job j
        WHERE j.status = :status
        AND j.applicationDeadline >= :today
        AND j.company.status = :companyStatus
        AND j.company.user.accountStatus = :accountStatus
        ORDER BY j.publishedAt DESC, j.id DESC
        """)
    List<Job> findAvailableJobs(
        @Param("status") JobStatus status,
        @Param("today") LocalDate today,
        @Param("companyStatus") ProfileStatus companyStatus,
        @Param("accountStatus") AccountStatus accountStatus
    );

}