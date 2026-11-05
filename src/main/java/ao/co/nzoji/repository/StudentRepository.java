package ao.co.nzoji.repository;

import ao.co.nzoji.model.Student;
import ao.co.nzoji.model.ProfileStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository
        extends JpaRepository<Student, Long> {

    Optional<Student> findByUserEmail(String email);

    Optional<Student> findByStudentNumber(
            String studentNumber
    );

    boolean existsByStudentNumber(
            String studentNumber
    );

    List<Student> findByStatus(
            ProfileStatus status
    );

    long countByStatus(ProfileStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Student s WHERE s.id = :id")
    Optional<Student> findByIdForUpdate(@Param("id") Long id);
    Optional<Student> findByUserId(Long userId);
}