package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.MarketplaceTutorResponse;
import com.tutor.tutor_backend.entity.SavedTutor;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.SavedTutorRepository;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SavedTutorService {

    private final SavedTutorRepository savedTutorRepository;
    private final UserRepository userRepository;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorMarketplaceService tutorMarketplaceService;

    @Transactional
    public void saveTutor(UUID studentId, UUID tutorId) {
        if (savedTutorRepository.existsByStudentIdAndTutorProfileId(studentId, tutorId)) {
            return; // Already saved
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        TutorProfile tutor = tutorProfileRepository.findByUserId(tutorId)
                .orElseThrow(() -> new RuntimeException("Tutor not found"));

        SavedTutor savedTutor = SavedTutor.builder()
                .student(student)
                .tutorProfile(tutor)
                .build();

        savedTutorRepository.save(savedTutor);
    }

    @Transactional
    public void removeSavedTutor(UUID studentId, UUID tutorId) {
        savedTutorRepository.deleteByStudentIdAndTutorProfileId(studentId, tutorId);
    }

    @Transactional(readOnly = true)
    public Page<MarketplaceTutorResponse> getSavedTutors(UUID studentId, Pageable pageable) {
        return savedTutorRepository.findByStudentId(studentId, pageable)
                .map(savedTutor -> tutorMarketplaceService.mapToResponse(savedTutor.getTutorProfile()));
    }

    @Transactional(readOnly = true)
    public boolean isTutorSaved(UUID studentId, UUID tutorId) {
        return savedTutorRepository.existsByStudentIdAndTutorProfileId(studentId, tutorId);
    }
}
