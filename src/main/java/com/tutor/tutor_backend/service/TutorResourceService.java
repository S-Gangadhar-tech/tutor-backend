package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.entity.TutorResource;
import com.tutor.tutor_backend.repository.TutorResourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TutorResourceService {

    private final TutorResourceRepository resourceRepository;
    private final S3Service s3Service;

    @Transactional
    public TutorResource uploadResource(UUID tutorId, MultipartFile file) {
        String url = s3Service.uploadResource(file);

        // Determine simple file type from extension
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "Unknown";
        String fileType = "document";
        if (fileName.toLowerCase().endsWith(".pdf")) fileType = "pdf";
        else if (fileName.toLowerCase().endsWith(".png") || fileName.toLowerCase().endsWith(".jpg") || fileName.toLowerCase().endsWith(".jpeg")) fileType = "image";
        
        // Convert size to human readable
        long bytes = file.getSize();
        String fileSize = formatSize(bytes);

        TutorResource resource = TutorResource.builder()
                .tutorId(tutorId)
                .name(fileName)
                .fileUrl(url)
                .fileType(fileType)
                .fileSize(fileSize)
                .sharedWith(0)
                .build();

        return resourceRepository.save(resource);
    }

    public List<TutorResource> getTutorResources(UUID tutorId) {
        return resourceRepository.findByTutorIdOrderByUploadedAtDesc(tutorId);
    }

    @Transactional
    public void deleteResource(UUID tutorId, UUID resourceId) {
        TutorResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        if (!resource.getTutorId().equals(tutorId)) {
            throw new RuntimeException("Unauthorized to delete this resource");
        }

        s3Service.deleteFile(resource.getFileUrl());
        resourceRepository.delete(resource);
    }

    private String formatSize(long v) {
        if (v < 1024) return v + " B";
        int z = (63 - Long.numberOfLeadingZeros(v)) / 10;
        return String.format("%.1f %sB", (double)v / (1L << (z*10)), " KMGTPE".charAt(z));
    }
}
