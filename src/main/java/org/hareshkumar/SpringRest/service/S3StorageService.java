package org.hareshkumar.SpringRest.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;

import javax.imageio.ImageIO;

import org.imgscalr.Scalr;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class S3StorageService {

    private final S3Client s3Client;
    private final String bucketName;
    private final String publicBaseUrl;

    public S3StorageService(
            @Value("${storage.s3.endpoint}") String endpoint,
            @Value("${storage.s3.region:auto}") String region,
            @Value("${storage.s3.access-key}") String accessKey,
            @Value("${storage.s3.secret-key}") String secretKey,
            @Value("${storage.s3.bucket}") String bucketName,
            @Value("${storage.s3.public-base-url}") String publicBaseUrl) {

        this.bucketName = bucketName;
        this.publicBaseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;

        this.s3Client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(true)
                .build();
    }

    public record UploadResult(String originalUrl, String thumbnailUrl, String originalKey, String thumbnailKey) {}

    public UploadResult uploadPhotoWithThumbnail(MultipartFile file, long albumId, String uniqueFileName, int thumbWidth)
            throws IOException {

        String contentType = file.getContentType() != null ? file.getContentType() : "image/jpeg";
        String format = contentType.contains("/") ? contentType.split("/")[1] : "jpg";

        String originalKey = "albums/" + albumId + "/photos/" + uniqueFileName;
        String thumbnailKey = "albums/" + albumId + "/thumbnails/" + uniqueFileName;

        // 1. Upload original image
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(originalKey)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromBytes(file.getBytes()));

        // 2. Generate imgscalr thumbnail in memory and upload
        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        BufferedImage thumbnail = Scalr.resize(originalImage, Scalr.Method.AUTOMATIC, thumbWidth);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(thumbnail, format, baos);

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(thumbnailKey)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromBytes(baos.toByteArray()));

        return new UploadResult(
                publicBaseUrl + "/" + originalKey,
                publicBaseUrl + "/" + thumbnailKey,
                originalKey,
                thumbnailKey);
    }

    public void deleteObject(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) return;
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .build());
    }
}