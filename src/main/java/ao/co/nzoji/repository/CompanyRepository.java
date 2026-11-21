package ao.co.nzoji.repository;

import ao.co.nzoji.model.Company;
import ao.co.nzoji.model.AccountStatus;
import org.springframework.data.domain.Pageable;
import ao.co.nzoji.model.ProfileStatus;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository
        extends JpaRepository<Company, Long> {

    Optional<Company> findByUserEmail(String email);

    Optional<Company> findByNif(String nif);

    boolean existsByNif(String nif);

    List<Company> findByStatus(ProfileStatus status);

    List<Company> findByStatusAndUserAccountStatus(
        ProfileStatus status, AccountStatus accountStatus, Pageable pageable);

    long countByStatus(ProfileStatus status);
}
