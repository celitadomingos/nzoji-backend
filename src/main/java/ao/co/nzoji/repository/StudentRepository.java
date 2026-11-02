
package ao.co.nzoji.repository;

import ao.co.nzoji.model.Student;
import ao.co.nzoji.model.ProfileStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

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
}