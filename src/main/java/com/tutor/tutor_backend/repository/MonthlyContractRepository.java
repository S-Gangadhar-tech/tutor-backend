package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MonthlyContractRepository extends JpaRepository<MonthlyContract, UUID> {

    List<MonthlyContract> findByTutorOrderByCreatedAtDesc(User tutor);

    List<MonthlyContract> findByStudentOrderByCreatedAtDesc(User student);

    List<MonthlyContract> findByTutorAndStatus(User tutor, MonthlyContract.ContractStatus status);

    List<MonthlyContract> findByStudentAndStatus(User student, MonthlyContract.ContractStatus status);

    List<MonthlyContract> findByStudentAndTutor(User student, User tutor);

    Optional<MonthlyContract> findByRazorpayOrderId(String orderId);
}
