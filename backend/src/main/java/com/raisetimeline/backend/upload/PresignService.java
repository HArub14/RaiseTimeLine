package com.raisetimeline.backend.upload;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

@Service
public class PresignService {

    @Value("${app.s3.bucket}")
    private String bucket;

    @Value("${app.s3.region}")
    private String region;

    @Value("${app.s3.presign-expiry-minutes}")
    private int expiryMinutes;

    public PresignResult presign(String folder, String originalFileName, String contentType) {
        String ext = extractExt(originalFileName);
        String key = folder + "/" + UUID.randomUUID() + ext;

        try (S3Presigner presigner = S3Presigner.builder().region(Region.of(region)).build()) {
            PutObjectRequest putReq = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .build();

            PresignedPutObjectRequest presigned = presigner.presignPutObject(
                    PutObjectPresignRequest.builder()
                            .signatureDuration(Duration.ofMinutes(expiryMinutes))
                            .putObjectRequest(putReq)
                            .build()
            );

            String imageUrl = "https://" + bucket + ".s3." + region + ".amazonaws.com/" + key;
            return new PresignResult(presigned.url().toString(), imageUrl);
        }
    }

    private String extractExt(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 ? fileName.substring(dot).toLowerCase() : "";
    }

    public record PresignResult(String uploadUrl, String imageUrl) {}
}
