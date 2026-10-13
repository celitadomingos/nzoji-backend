package ao.co.nzoji.repository;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ao.co.nzoji.model.User;

public interface CompanyRepository extends JpaRepository<User, Long>{
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
