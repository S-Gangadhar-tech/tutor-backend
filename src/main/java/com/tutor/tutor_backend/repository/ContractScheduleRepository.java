package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.ContractSchedule;
import com.tutor.tutor_backend.entity.MonthlyContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ContractScheduleRepository extends JpaRepository<ContractSchedule, UUID> {
    
    List<ContractSchedule> findByContract(MonthlyContract contract);
}
