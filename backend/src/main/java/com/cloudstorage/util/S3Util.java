package com.cloudstorage.util;

import com.amazonaws.HttpMethod;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.GeneratePresignedUrlRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Component
public class S3Util {
    
    @Value("${app.aws.endpoint:}")
    private String endpoint;
    
    @Value("${app.aws.region}")
    private String region;
    
    @Value("${app.aws.access-key}")
    private String accessKey;
    
    @Value("${app.aws.secret-key}")
    private String secretKey;
    
    @Value("${app.s3.bucket}")
    private String bucket;
    
    @Value("${app.s3.use-path-style}")
    private boolean usePathStyle;
    
    @Value("${app.s3.presigned-url-expiration-minutes}")
    private long presignedUrlExpirationMinutes;
    
    private AmazonS3 s3Client;
    
    private AmazonS3 getS3Client() {
        if (s3Client == null) {
            BasicAWSCredentials credentials = new BasicAWSCredentials(accessKey, secretKey);
            AmazonS3ClientBuilder builder = AmazonS3ClientBuilder.standard()
                    .withCredentials(new AWSStaticCredentialsProvider(credentials))
                    .withPathStyleAccessEnabled(usePathStyle);
            
            if (endpoint != null && !endpoint.isEmpty()) {
                builder.withEndpointConfiguration(
                        new AwsClientBuilder.EndpointConfiguration(endpoint, region));
            } else {
                builder.withRegion(region);
            }
            
            s3Client = builder.build();
        }
        return s3Client;
    }
    
    public URL generatePresignedUploadUrl(String s3Key) {
        Instant expiration = Instant.now().plus(presignedUrlExpirationMinutes, ChronoUnit.MINUTES);
        
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucket, s3Key)
                .withMethod(HttpMethod.PUT)
                .withExpiration(Date.from(expiration));
        
        return getS3Client().generatePresignedUrl(request);
    }
    
    public URL generatePresignedDownloadUrl(String s3Key) {
        Instant expiration = Instant.now().plus(presignedUrlExpirationMinutes, ChronoUnit.MINUTES);
        
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucket, s3Key)
                .withMethod(HttpMethod.GET)
                .withExpiration(Date.from(expiration));
        
        return getS3Client().generatePresignedUrl(request);
    }
    
    public void deleteObject(String s3Key) {
        getS3Client().deleteObject(bucket, s3Key);
    }
    
    public boolean doesObjectExist(String s3Key) {
        return getS3Client().doesObjectExist(bucket, s3Key);
    }
}
