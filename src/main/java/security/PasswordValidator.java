package security;

public final class PasswordValidator {
    public enum Strength { WEAK, MEDIUM, STRONG }
    private PasswordValidator() {}

    public static String validateForRegistration(String username, char[] password) {
        if (username == null || username.trim().length() < 3) return "Username must contain at least 3 characters.";
        if (username.trim().length() > 40) return "Username must be 40 characters or fewer.";
        if (password == null || password.length < 8) return "Password must contain at least 8 characters.";
        if (password.length > 128) return "Password must be 128 characters or fewer.";
        if (strength(password) == Strength.WEAK) return "Choose a stronger password with a mix of character types.";
        return null;
    }

    public static Strength strength(char[] password) {
        if (password == null || password.length < 8) return Strength.WEAK;
        boolean lower=false, upper=false, digit=false, special=false;
        for (char ch : password) {
            if (Character.isLowerCase(ch)) lower=true;
            else if (Character.isUpperCase(ch)) upper=true;
            else if (Character.isDigit(ch)) digit=true;
            else special=true;
        }
        int kinds = (lower?1:0)+(upper?1:0)+(digit?1:0)+(special?1:0);
        if (password.length >= 12 && kinds >= 3) return Strength.STRONG;
        if (kinds >= 2) return Strength.MEDIUM;
        return Strength.WEAK;
    }
}
