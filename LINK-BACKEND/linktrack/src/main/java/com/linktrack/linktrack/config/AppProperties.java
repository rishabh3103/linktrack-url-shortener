package com.linktrack.linktrack.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Strongly typed application configuration bound from {@code app.*} properties.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrl = "http://localhost:8080";
    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private RateLimit rateLimit = new RateLimit();
    private Redis redis = new Redis();
    private Cache cache = new Cache();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "";
        private long expirationMs = 86_400_000L;
        private long idleTimeoutMs = 900_000L;
        private boolean invalidateOnRestart = true;
    }

    @Getter
    @Setter
    public static class Security {
        private String ipHashSalt = "";
        private boolean trustProxyGeoHeaders = false;
    }

    @Getter
    @Setter
    public static class RateLimit {
        private int authMaxRequests = 20;
        private int authWindowSeconds = 60;
        private int loginEmailMaxRequests = 10;
        private int loginEmailWindowSeconds = 600;
        private int changePasswordMaxRequests = 5;
        private int changePasswordWindowSeconds = 600;
        private int urlCreateMaxRequests = 30;
        private int urlCreateWindowSeconds = 60;
        private int redirectMaxRequests = 120;
        private int redirectWindowSeconds = 60;
    }

    @Getter
    @Setter
    public static class SafeBrowsing {
        private String apiKey = "";
        private long timeoutMs = 2500L;
    }

    private SafeBrowsing safeBrowsing = new SafeBrowsing();

    @Getter
    @Setter
    public static class Redis {
        private boolean enabled = false;
    }

    @Getter
    @Setter
    public static class Cache {
        private long redirectTtlSeconds = 300L;
    }
}
