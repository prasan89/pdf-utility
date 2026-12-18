package com.pdfutil.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
@Data
public class AppConfig {
    private JwtConfig jwt = new JwtConfig();
    private GcsConfig gcs = new GcsConfig();
    private PubSubConfig pubsub = new PubSubConfig();
    private WorkerConfig workers = new WorkerConfig();
    private CorsConfig cors = new CorsConfig();
    private SecurityConfig security = new SecurityConfig();
    private StorageConfig storage = new StorageConfig();
    private String frontendUrl = "http://localhost:3000";

    @Data
    public static class JwtConfig {
        private String secret;
        private long accessTokenExpiry = 900;
        private long refreshTokenExpiry = 2592000;
    }

    @Data
    public static class GcsConfig {
        private String projectId;
        private BucketConfig buckets = new BucketConfig();
        private long signedUrlExpiryUpload = 900;
        private long signedUrlExpiryDownload = 3600;
        private boolean useLocalStorage = false;
        private String localStoragePath = "/tmp/pdfutil-local";

        @Data
        public static class BucketConfig {
            private String uploads;
            private String processingTemp;
            private String results;
            private String userAssets;
        }
    }

    @Data
    public static class PubSubConfig {
        private String pdfJobsTopic;
        private String pdfJobsSubscription;
        private String jobEventsTopic;
        private String jobEventsSubscription;
    }

    @Data
    public static class WorkerConfig {
        private int maxInstances = 5;
        private long maxFileSize = 524288000;
        private int maxProcessingTime = 300;
        private int maxConcurrentJobs = 5;
    }

    @Data
    public static class CorsConfig {
        private String allowedOrigins = "http://localhost:3000";
    }

    @Data
    public static class SecurityConfig {
        private RateLimitConfig rateLimit = new RateLimitConfig();

        @Data
        public static class RateLimitConfig {
            private boolean enabled = true;
            private int requestsPerMinute = 60;
            private int requestsPerMinuteAuth = 200;
        }
    }

    @Data
    public static class StorageConfig {
        private ResultsTtlConfig resultsTtlDays = new ResultsTtlConfig();

        @Data
        public static class ResultsTtlConfig {
            private int free = 7;
            private int pro = 30;
            private int business = 90;
        }
    }
}
