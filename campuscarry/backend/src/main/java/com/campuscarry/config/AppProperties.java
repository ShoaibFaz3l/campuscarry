package com.campuscarry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Umbrella binding for the remaining {@code app.*} namespaces that Phase 1
 * (and later phases) rely on: CORS origins, OTP policy, escrow policy,
 * storage locations, and trust-score defaults.
 */
public class AppProperties {

    @ConfigurationProperties(prefix = "app.cors")
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>();

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    @ConfigurationProperties(prefix = "app.otp")
    public static class Otp {
        private int length = 6;
        private int ttlMinutes = 10;
        private int maxAttempts = 5;

        public int getLength() {
            return length;
        }

        public void setLength(int length) {
            this.length = length;
        }

        public int getTtlMinutes() {
            return ttlMinutes;
        }

        public void setTtlMinutes(int ttlMinutes) {
            this.ttlMinutes = ttlMinutes;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }
    }

    @ConfigurationProperties(prefix = "app.escrow")
    public static class Escrow {
        private int holdDays = 7;
        private BigDecimal platformFeePercent = BigDecimal.valueOf(8.0);

        public int getHoldDays() {
            return holdDays;
        }

        public void setHoldDays(int holdDays) {
            this.holdDays = holdDays;
        }

        public BigDecimal getPlatformFeePercent() {
            return platformFeePercent;
        }

        public void setPlatformFeePercent(BigDecimal platformFeePercent) {
            this.platformFeePercent = platformFeePercent;
        }
    }

    @ConfigurationProperties(prefix = "app.storage")
    public static class Storage {
        private String receiptsDir = "/data/receipts";
        private String disputeEvidenceDir = "/data/dispute-evidence";
        private String studentIdDir = "/data/student-ids";
        private String avatarDir = "/data/avatars";
        private String publicBaseUrl = "http://localhost:8080/api/v1/files";

        public String getReceiptsDir() {
            return receiptsDir;
        }

        public void setReceiptsDir(String receiptsDir) {
            this.receiptsDir = receiptsDir;
        }

        public String getDisputeEvidenceDir() {
            return disputeEvidenceDir;
        }

        public void setDisputeEvidenceDir(String disputeEvidenceDir) {
            this.disputeEvidenceDir = disputeEvidenceDir;
        }

        public String getStudentIdDir() {
            return studentIdDir;
        }

        public void setStudentIdDir(String studentIdDir) {
            this.studentIdDir = studentIdDir;
        }

        public String getAvatarDir() {
            return avatarDir;
        }

        public void setAvatarDir(String avatarDir) {
            this.avatarDir = avatarDir;
        }

        public String getPublicBaseUrl() {
            return publicBaseUrl;
        }

        public void setPublicBaseUrl(String publicBaseUrl) {
            this.publicBaseUrl = publicBaseUrl;
        }
    }

    @ConfigurationProperties(prefix = "app.trust")
    public static class Trust {
        private BigDecimal initialScore = BigDecimal.valueOf(50.0);
        private BigDecimal minScoreToAcceptTask = BigDecimal.valueOf(20.0);

        public BigDecimal getInitialScore() {
            return initialScore;
        }

        public void setInitialScore(BigDecimal initialScore) {
            this.initialScore = initialScore;
        }

        public BigDecimal getMinScoreToAcceptTask() {
            return minScoreToAcceptTask;
        }

        public void setMinScoreToAcceptTask(BigDecimal minScoreToAcceptTask) {
            this.minScoreToAcceptTask = minScoreToAcceptTask;
        }
    }
}
