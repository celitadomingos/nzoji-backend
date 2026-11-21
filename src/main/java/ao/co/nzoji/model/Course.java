package ao.co.nzoji.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name = "academic_courses")
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=150) private String name;
    @Column(nullable=false, unique=true, length=40) private String code;
    @Column(nullable=false) private boolean active = true;
    @Column(nullable=false, updatable=false) private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @PrePersist void create() { createdAt=LocalDateTime.now(); updatedAt=createdAt; }
    @PreUpdate void update() { updatedAt=LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public String getCode() { return code; }
    public void setCode(String value) { code=value; }
    public boolean isActive() { return active; }
    public void setActive(boolean value) { active=value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    @ManyToOne(optional = false) @JoinColumn(name = "department_id")
    private Department department;
    public Department getDepartment() { return department; }
    public void setDepartment(Department value) { department = value; }
}
