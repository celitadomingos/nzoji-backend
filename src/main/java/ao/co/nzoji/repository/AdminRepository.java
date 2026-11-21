package ao.co.nzoji.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ao.co.nzoji.model.Admin;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByUserId(Long userId);
    boolean existsByUserId(Long userId);

}
