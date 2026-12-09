package com.linktrack.linktrack.service;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Extracts browser, operating system, and device category from HTTP User-Agent headers.
 */
@Component
public class UserAgentParser {

    public record ClientInfo(String browser, String operatingSystem, String deviceType) {}

    public ClientInfo parse(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return new ClientInfo("Unknown", "Unknown", "Unknown");
        }

        String ua = userAgent.toLowerCase(Locale.ROOT);
        String deviceType = detectDeviceType(ua);
        String os = detectOperatingSystem(ua);
        String browser = detectBrowser(ua);
        return new ClientInfo(browser, os, deviceType);
    }

    private String detectDeviceType(String ua) {
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider") || ua.contains("curl")) {
            return "Bot";
        }
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) {
            return "Tablet";
        }
        if (ua.contains("mobi") || ua.contains("iphone") || ua.contains("android")) {
            return "Mobile";
        }
        return "Desktop";
    }

    private String detectOperatingSystem(String ua) {
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ipod")) {
            return "iOS";
        }
        if (ua.contains("android")) {
            return "Android";
        }
        if (ua.contains("windows")) {
            return "Windows";
        }
        if (ua.contains("mac os x") || ua.contains("macintosh")) {
            return "macOS";
        }
        if (ua.contains("cros")) {
            return "ChromeOS";
        }
        if (ua.contains("linux")) {
            return "Linux";
        }
        return "Other";
    }

    private String detectBrowser(String ua) {
        if (ua.contains("edg/") || ua.contains("edge/")) {
            return "Edge";
        }
        if (ua.contains("opr/") || ua.contains("opera")) {
            return "Opera";
        }
        if (ua.contains("samsungbrowser")) {
            return "Samsung Internet";
        }
        if (ua.contains("firefox/") || ua.contains("fxios")) {
            return "Firefox";
        }
        if (ua.contains("chrome/") || ua.contains("crios")) {
            return "Chrome";
        }
        if (ua.contains("safari/") && !ua.contains("chrome")) {
            return "Safari";
        }
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("curl")) {
            return "Bot/CLI";
        }
        return "Other";
    }
}
