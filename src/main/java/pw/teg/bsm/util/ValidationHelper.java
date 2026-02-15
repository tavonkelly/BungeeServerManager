package pw.teg.bsm.util;

import java.util.regex.Pattern;

/**
 * Utility class for input validation
 */
public class ValidationHelper {

    // Server name should be alphanumeric with underscores and hyphens, max 64 chars
    private static final Pattern SERVER_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]+$");
    private static final int MAX_SERVER_NAME_LENGTH = 64;
    private static final int MAX_MOTD_LENGTH = 128;

    /**
     * Validates a server name
     * @param name The server name to validate
     * @return Validation result with error message if invalid
     */
    public static ValidationResult validateServerName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return ValidationResult.failure("Server name cannot be empty");
        }

        if (name.length() > MAX_SERVER_NAME_LENGTH) {
            return ValidationResult.failure("Server name cannot exceed " + MAX_SERVER_NAME_LENGTH + " characters");
        }

        if (!SERVER_NAME_PATTERN.matcher(name).matches()) {
            return ValidationResult.failure("Server name can only contain letters, numbers, underscores, and hyphens");
        }

        return ValidationResult.success();
    }

    /**
     * Validates a MOTD (Message of the Day)
     * @param motd The MOTD to validate
     * @return Validation result with error message if invalid
     */
    public static ValidationResult validateMotd(String motd) {
        if (motd != null && motd.length() > MAX_MOTD_LENGTH) {
            return ValidationResult.failure("MOTD cannot exceed " + MAX_MOTD_LENGTH + " characters");
        }

        return ValidationResult.success();
    }

    /**
     * Result of a validation check
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult success() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult failure(String errorMessage) {
            return new ValidationResult(false, errorMessage);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
