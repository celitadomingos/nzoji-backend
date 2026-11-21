package ao.co.nzoji.repository;

import ao.co.nzoji.model.CompanyValidationHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyValidationHistoryRepository
        extends JpaRepository<CompanyValidationHistory, Long> {

    List<CompanyValidationHistory>findByCompanyIdOrderByCreatedAtDescIdDesc(
            Long companyId
        );
}
