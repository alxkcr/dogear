package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.covers.CoversApi.CoverImage;
import com.alexkuchar.dogear.covers.CoversApi.CoverImages;
import java.util.Arrays;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

class CoverStorage {

    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final S3Client s3;
    private final String bucket;

    CoverStorage(S3Client s3, String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    void initializePublicBucket() {
        try {
            s3.headBucket(request -> request.bucket(bucket));
        } catch (NoSuchBucketException exception) {
            s3.createBucket(request -> request.bucket(bucket));
        }
        s3.putBucketPolicy(request -> request.bucket(bucket).policy("""
                {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},\
                "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}""".formatted(bucket)));
    }

    boolean contains(long coverId) {
        return Arrays.stream(CoverSize.values()).allMatch(size -> exists(size.key(coverId)));
    }

    void store(long coverId, CoverImages images) {
        put(CoverSize.MEDIUM.key(coverId), images.medium());
        put(CoverSize.LARGE.key(coverId), images.large());
    }

    void delete(long coverId) {
        for (var size : CoverSize.values()) {
            s3.deleteObject(request -> request.bucket(bucket).key(size.key(coverId)));
        }
    }

    private boolean exists(String key) {
        try {
            s3.headObject(request -> request.bucket(bucket).key(key));
            return true;
        } catch (NoSuchKeyException exception) {
            return false;
        }
    }

    private void put(String key, CoverImage image) {
        s3.putObject(request -> request.bucket(bucket).key(key)
                        .contentType(image.contentType())
                        .cacheControl(CACHE_CONTROL),
                RequestBody.fromBytes(image.bytes()));
    }
}
