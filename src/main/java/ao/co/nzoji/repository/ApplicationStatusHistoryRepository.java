package ao.co.nzoji.repository;

import ao.co.nzoji.model.ApplicationStatusHistory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationStatusHistoryRepository
        extends JpaRepository<ApplicationStatusHistory, Long> {

    List<ApplicationStatusHistory>
        findByApplicationIdOrderByCreatedAtAscIdAsc(
            Long applicationId
        );
}
