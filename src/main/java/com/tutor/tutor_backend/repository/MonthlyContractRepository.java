package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MonthlyContractRepository extends JpaRepository<MonthlyContract, UUID> {

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "schedules"})
    List<MonthlyContract> findByTutorOrderByCreatedAtDesc(User tutor);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"tutor", "schedules"})
    List<MonthlyContract> findByStudentOrderByCreatedAtDesc(User student);

    List<MonthlyContract> findByTutorAndStatus(User tutor, MonthlyContract.ContractStatus status);

    List<MonthlyContract> findByStudentAndStatus(User student, MonthlyContract.ContractStatus status);

    List<MonthlyContract> findByStudentAndTutor(User student, User tutor);

    Optional<MonthlyContract> findByRazorpayOrderId(String orderId);

    @Query("SELECT m FROM MonthlyContract m WHERE " +
           "(:status IS NULL OR m.status = :status) AND " +
           "(:search = '' OR " +
           "LOWER(m.student.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(m.student.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(m.student.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(m.tutor.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(m.tutor.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(m.tutor.email) LIKE LOWER(CONCAT('%', :search, '%')))")
    org.springframework.data.domain.Page<MonthlyContract> findTransactions(
            @org.springframework.data.repository.query.Param("status") MonthlyContract.ContractStatus status,
            @org.springframework.data.repository.query.Param("search") String search,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT new com.tutor.tutor_backend.dto.TransactionStatsDto(" +
           "SUM(m.monthlyFee), " +
           "COUNT(m.id), " +
           "SUM(CASE WHEN m.status = 'ACTIVE' THEN 1L ELSE 0L END), " +
           "SUM(CASE WHEN m.status = 'PENDING_PAYMENT' THEN 1L ELSE 0L END)) " +
           "FROM MonthlyContract m")
    com.tutor.tutor_backend.dto.TransactionStatsDto getTransactionStats();
}
