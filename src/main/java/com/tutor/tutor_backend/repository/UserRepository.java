package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.Role;
import com.tutor.tutor_backend.entity.TutorVerificationStatus;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

        Optional<User> findByEmail(String email);

        boolean existsByEmail(String email);

        long countByRole(Role role);

        java.util.List<User> findByRole(Role role);

        @Query("""
                        SELECT u FROM User u
                        WHERE u.role = :role
                          AND (:status IS NULL
                               OR u.verificationStatus = :status
                               OR (:status = com.tutor.tutor_backend.entity.TutorVerificationStatus.NOT_STARTED AND u.verificationStatus IS NULL))
                          AND (:search IS NULL OR :search = ''
                               OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                               OR LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :search, '%'))
                               OR LOWER(u.email)     LIKE LOWER(CONCAT('%', :search, '%')))
                        ORDER BY u.createdAt DESC
                        """)
        Page<User> findTutorsByStatusAndSearch(
                        @Param("role") Role role,
                        @Param("status") TutorVerificationStatus status,
                        @Param("search") String search,
                        Pageable pageable);
}
