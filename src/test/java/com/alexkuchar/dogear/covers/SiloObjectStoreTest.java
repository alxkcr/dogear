package com.alexkuchar.dogear.covers;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SiloObjectStoreTest {

    @Container
    private static final MinIOContainer SILO = new MinIOContainer(
            DockerImageName.parse("pgsty/silo:RELEASE.2026-11-12T00-00-00Z").asCompatibleSubstituteFor("minio/minio"));

    @Test
    void storesAndReturnsObjectsThroughTheS3Api() {
        try (var s3 = S3Client.builder()
                .endpointOverride(URI.create(SILO.getS3URL()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(SILO.getUserName(), SILO.getPassword())))
                .forcePathStyle(true)
                .build()) {
            s3.createBucket(b -> b.bucket("covers"));
            s3.putObject(b -> b.bucket("covers").key("OL1W-M.jpg").contentType("image/jpeg"),
                    RequestBody.fromString("cover bytes"));

            var object = s3.getObjectAsBytes(b -> b.bucket("covers").key("OL1W-M.jpg"));

            assertThat(object.asUtf8String()).isEqualTo("cover bytes");
            assertThat(object.response().contentType()).isEqualTo("image/jpeg");
        }
    }
}
