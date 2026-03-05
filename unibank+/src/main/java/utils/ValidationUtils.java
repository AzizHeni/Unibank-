package utils;
import java.util.regex.Pattern;
public class ValidationUtils {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^(\\+216)?[0-9]{8}$"
    );
    private static final Pattern CIN_PATTERN = Pattern.compile(
        "^[0-9]{8}$"
    );
    private static final Pattern NAME_PATTERN = Pattern.compile(
        "^[a-zA-ZÀ-ÿ\\s'-]{2,50}$"
    );
    public static ValidationResult validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return new ValidationResult(false, "L'email est requis");
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return new ValidationResult(false, "Format d'email invalide");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return new ValidationResult(false, "Le mot de passe est requis");
        }
        if (password.length() < 8) {
            return new ValidationResult(false, "Le mot de passe doit contenir au moins 8 caractères");
        }
        boolean hasUppercase = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLowercase = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
        if (!hasUppercase) {
            return new ValidationResult(false, "Le mot de passe doit contenir au moins une majuscule");
        }
        if (!hasLowercase) {
            return new ValidationResult(false, "Le mot de passe doit contenir au moins une minuscule");
        }
        if (!hasDigit) {
            return new ValidationResult(false, "Le mot de passe doit contenir au moins un chiffre");
        }
        if (!hasSpecial) {
            return new ValidationResult(false, "Le mot de passe doit contenir au moins un caractère spécial");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validatePasswordConfirmation(String password, String confirmation) {
        if (confirmation == null || confirmation.isEmpty()) {
            return new ValidationResult(false, "La confirmation du mot de passe est requise");
        }
        if (!password.equals(confirmation)) {
            return new ValidationResult(false, "Les mots de passe ne correspondent pas");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validateName(String name, String fieldName) {
        if (name == null || name.trim().isEmpty()) {
            return new ValidationResult(false, fieldName + " est requis");
        }
        if (name.trim().length() < 2) {
            return new ValidationResult(false, fieldName + " doit contenir au moins 2 caractères");
        }
        if (name.trim().length() > 50) {
            return new ValidationResult(false, fieldName + " ne doit pas dépasser 50 caractères");
        }
        if (!NAME_PATTERN.matcher(name.trim()).matches()) {
            return new ValidationResult(false, fieldName + " contient des caractères invalides");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validatePhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return new ValidationResult(true, null);
        }
        String cleanPhone = phone.replaceAll("[\\s-]", "");
        if (!PHONE_PATTERN.matcher(cleanPhone).matches()) {
            return new ValidationResult(false, "Format de téléphone invalide (ex: 12345678 ou +21612345678)");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validateCIN(String cin) {
        if (cin == null || cin.trim().isEmpty()) {
            return new ValidationResult(true, null);
        }
        if (!CIN_PATTERN.matcher(cin.trim()).matches()) {
            return new ValidationResult(false, "Le CIN doit contenir exactement 8 chiffres");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validateRequired(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return new ValidationResult(false, fieldName + " est requis");
        }
        return new ValidationResult(true, null);
    }
    public static ValidationResult validateLength(String value, String fieldName, int min, int max) {
        if (value == null) {
            return new ValidationResult(false, fieldName + " est requis");
        }
        if (value.length() < min) {
            return new ValidationResult(false, fieldName + " doit contenir au moins " + min + " caractères");
        }
        if (value.length() > max) {
            return new ValidationResult(false, fieldName + " ne doit pas dépasser " + max + " caractères");
        }
        return new ValidationResult(true, null);
    }
    public static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;
        public ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }
        public boolean isValid() {
            return valid;
        }
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
