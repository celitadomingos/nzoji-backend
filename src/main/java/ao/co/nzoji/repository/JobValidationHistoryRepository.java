package ao.co.nzoji.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ao.co.nzoji.model.JobValidationHistory;

public interface JobValidationHistoryRepository  extends JpaRepository<JobValidationHistory, Long> {

    List<JobValidationHistory>findByJobIdOrderByCreatedAtDescIdDesc(Long jobId);
}