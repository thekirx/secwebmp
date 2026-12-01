package Controller;

import java.util.regex.Pattern;

/**
 * Central whitelist validation. Every check is reject-by-default: input that
 * does not fully match is refused, never trimmed or "cleaned".
 */
public final class Validator {

    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 20;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 64;
    public static final int PRODUCT_NAME_MAX = 50;
    public static final int SEARCH_MAX = 50;
    public static final int STOCK_MAX = 9999;
    public static final double PRICE_MAX = 999999.99;

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9]{" + USERNAME_MIN + "," + USERNAME_MAX + "}$");
    // Printable ASCII (no spaces), with at least one upper, lower, digit and symbol.
    private static final Pattern PASSWORD_CHARS = Pattern.compile("^[\\x21-\\x7E]{" + PASSWORD_MIN + "," + PASSWORD_MAX + "}$");
    private static final Pattern HAS_UPPER = Pattern.compile("[A-Z]");
    private static final Pattern HAS_LOWER = Pattern.compile("[a-z]");
    private static final Pattern HAS_DIGIT = Pattern.compile("[0-9]");
    private static final Pattern HAS_SYMBOL = Pattern.compile("[^A-Za-z0-9]");
    // Words of letters/digits separated by single spaces.
    private static final Pattern PRODUCT_NAME = Pattern.compile("^[A-Za-z0-9]+( [A-Za-z0-9]+)*$");
    private static final Pattern SEARCH = Pattern.compile("^[A-Za-z0-9]+( [A-Za-z0-9]+)*$");
    private static final Pattern WHOLE_NUMBER = Pattern.compile("^[0-9]{1,4}$");
    private static final Pattern PRICE = Pattern.compile("^[0-9]{1,6}(\\.[0-9]{1,2})?$");

    private Validator() {}

    public static boolean isValidUsername(String value) {
        return value != null && USERNAME.matcher(value).matches();
    }

    /** Full password policy, used when creating or changing a password. */
    public static boolean isValidNewPassword(char[] value) {
        if (value == null) {
            return false;
        }
        String s = new String(value);
        return PASSWORD_CHARS.matcher(s).matches()
            && HAS_UPPER.matcher(s).find()
            && HAS_LOWER.matcher(s).find()
            && HAS_DIGIT.matcher(s).find()
            && HAS_SYMBOL.matcher(s).find();
    }

    /** Login only checks length/charset so no policy details leak. */
    public static boolean isValidLoginPassword(char[] value) {
        if (value == null || value.length < 1 || value.length > PASSWORD_MAX) {
            return false;
        }
        for (char c : value) {
            if (c < 0x21 || c > 0x7E) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidRole(int role) {
        return role >= 1 && role <= 5;
    }

    public static boolean isValidProductName(String value) {
        return value != null && value.length() <= PRODUCT_NAME_MAX && PRODUCT_NAME.matcher(value).matches();
    }

    public static boolean isValidSearch(String value) {
        return value != null && value.length() <= SEARCH_MAX && SEARCH.matcher(value).matches();
    }

    /** Stock level 0-9999, or null if invalid. */
    public static Integer parseStock(String value) {
        if (value == null || !WHOLE_NUMBER.matcher(value).matches()) {
            return null;
        }
        int n = Integer.parseInt(value);
        return (n >= 0 && n <= STOCK_MAX) ? n : null;
    }

    /** Purchase quantity 1-9999, or null if invalid. */
    public static Integer parseQuantity(String value) {
        Integer n = parseStock(value);
        return (n != null && n >= 1) ? n : null;
    }

    /** Price 0.01-999999.99, or null if invalid. */
    public static Double parsePrice(String value) {
        if (value == null || !PRICE.matcher(value).matches()) {
            return null;
        }
        double d = Double.parseDouble(value);
        return (d >= 0.01 && d <= PRICE_MAX) ? d : null;
    }

    public static String passwordPolicyText() {
        return "Password must be " + PASSWORD_MIN + "-" + PASSWORD_MAX + " characters with no spaces, "
            + "and include an uppercase letter, a lowercase letter, a digit and a symbol.";
    }

    public static String usernamePolicyText() {
        return "Username must be " + USERNAME_MIN + "-" + USERNAME_MAX + " letters or digits only.";
    }
}
