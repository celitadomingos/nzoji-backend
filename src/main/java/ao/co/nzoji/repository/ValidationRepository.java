package ao.co.nzoji.repository;

import ao.co.nzoji.model.ValidationHistory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ValidationRepository extends JpaRepository<ValidationHistory, Long> {

    List<ValidationHistory>findByStudentIdOrderByCreatedAtDescIdDesc(  Long studentId );
}
