package com.tutor.tutor_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
public class S3Service {

    private S3Client s3Client;

    @Autowired(required = false)
    public void setS3Client(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Value("${app.aws.s3.bucket-name}")
    private String bucketName;

    @Value("${app.aws.s3.region}")
    private String region;

    public String uploadProfileImage(MultipartFile file) {
        if (s3Client == null) {
            System.err.println("S3Client is not configured. Skipping upload and returning placeholder.");
            return "/placeholder-avatar.png";
        }

        String fileName = "profiles/" + UUID.randomUUID() + "_" + file.getOriginalFilename();

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(fileName)
                    .contentType(file.getContentType())
                    .build();

            s3Client.putObject(putObjectRequest,
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            // Return the public URL
            return String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, fileName);

        } catch (IOException e) {
            throw new RuntimeException("Failed to upload image to S3", e);
        }
    }

    public String uploadResource(MultipartFile file) {
        if (s3Client == null) {
            System.err.println("S3Client is not configured. Skipping upload and returning placeholder.");
            return "/placeholder-resource.pdf";
        }

        String fileName = "resources/" + UUID.randomUUID() + "_" + file.getOriginalFilename();

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(fileName)
                    .contentType(file.getContentType())
                    .build();

            s3Client.putObject(putObjectRequest,
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            // Return the public URL
            return String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, fileName);

        } catch (IOException e) {
            throw new RuntimeException("Failed to upload resource to S3", e);
        }
    }

    public void deleteFile(String fileUrl) {
        if (s3Client == null || fileUrl == null || !fileUrl.contains(".amazonaws.com/")) {
            return;
        }

        try {
            // Extract key from URL: https://bucket.s3.region.amazonaws.com/key
            String[] parts = fileUrl.split(".amazonaws.com/");
            if (parts.length < 2)
                return;
            String key = parts[1];

            s3Client.deleteObject(builder -> builder.bucket(bucketName).key(key).build());
        } catch (Exception e) {
            // Log error but don't fail the request (best effort cleanup)
            System.err.println("Failed to delete S3 object: " + fileUrl);
        }
    }
}
