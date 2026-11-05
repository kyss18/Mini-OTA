package com.Mini_OTA.rebuild.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

// Cloudflare R2 tương thích S3 API — dùng thẳng AWS SDK v2, chỉ đổi endpoint
// sang <accountId>.r2.cloudflarestorage.com và region "auto". Credential lấy
// từ biến môi trường thật (xem application.properties: r2.access-key/
// secret-key đọc từ ${R2_ACCESS_KEY}/${R2_SECRET_KEY}) — KHÔNG hardcode ở
// đây, KHÔNG commit giá trị thật vào application.properties/git.
@Configuration
public class R2Config {
    @Value("${r2.account-id}")
    private String accountId;

    @Value("${r2.access-key}")
    private String accessKey;

    @Value("${r2.secret-key}")
    private String secretKey;

    private URI endpoint() {
        return URI.create("https://" + accountId + ".r2.cloudflarestorage.com");
    }

    private StaticCredentialsProvider credentials() {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }

    // @Lazy ở NGAY bean này (không chỉ ở phía inject của MediaService) —
    // Spring mặc định dựng SẴN mọi singleton bean lúc context refresh
    // (preInstantiateSingletons), bất kể có ai inject @Lazy hay không; chỉ
    // đánh dấu lazy tại đây mới thật sự hoãn việc build S3Presigner tới lúc
    // có người dùng thật (đã tự vấp: thiếu bước này, thiếu credential R2 làm
    // sập toàn bộ app lúc khởi động dù chưa ai gọi API media nào).
    //
    // Dùng để ký presigned PUT URL cho FE upload thẳng lên R2.
    @Bean
    @Lazy
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .region(Region.of("auto"))
                .endpointOverride(endpoint())
                .credentialsProvider(credentials())
                .build();
    }

    // Dùng cho thao tác xoá object (MediaService.delete) — S3Presigner chỉ
    // ký URL, không tự gọi API xoá được.
    @Bean
    @Lazy
    public S3Client s3Client() {
        return S3Client.builder()
                .region(Region.of("auto"))
                .endpointOverride(endpoint())
                .credentialsProvider(credentials())
                .build();
    }
}
