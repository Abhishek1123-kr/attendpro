package com.attendpro.repository;

import com.attendpro.entity.Student;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByBarcodeIdentifier(String barcodeIdentifier);
    Optional<Student> findByEnrollmentNumberIgnoreCase(String enrollmentNumber);
    Optional<Student> findByUserId(Long userId);
    boolean existsByEnrollmentNumberIgnoreCase(String enrollmentNumber);
    boolean existsByBarcodeIdentifier(String barcodeIdentifier);
    boolean existsByClassroomIdAndRollNumberIgnoreCase(Long classroomId, String rollNumber);

    List<Student> findByClassroomIdAndActiveTrueOrderByRollNumberAsc(Long classroomId);
    List<Student> findByInstitutionIdAndActiveTrueOrderByRollNumberAsc(Long institutionId);

    @Query("""
        SELECT s FROM Student s
        WHERE s.institution.id = :institutionId
          AND (:classId IS NULL OR s.classroom.id = :classId)
          AND (:activeOnly = false OR s.active = true)
          AND (:query IS NULL OR :query = '' OR
               LOWER(s.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(s.enrollmentNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(s.rollNumber) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY s.rollNumber ASC
        """)
    Page<Student> searchStudents(
        @Param("institutionId") Long institutionId,
        @Param("classId") Long classId,
        @Param("activeOnly") boolean activeOnly,
        @Param("query") String query,
        Pageable pageable
    );
}
