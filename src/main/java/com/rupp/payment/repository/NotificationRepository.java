package com.rupp.payment.repository;

import com.rupp.payment.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    long countByStudentIdAndReadFalse(Long studentId);

    Optional<Notification> findByIdAndStudentId(Long id, Long studentId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.student.id = :studentId AND n.read = false")
    int markAllReadByStudentId(@Param("studentId") Long studentId);
}
