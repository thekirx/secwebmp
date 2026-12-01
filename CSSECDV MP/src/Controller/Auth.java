package Controller;

import Model.User;

/**
 * Authentication logic: login, registration and re-authentication.
 * Every failure path returns the same generic result, and any unexpected
 * error results in "denied".
 */
public class Auth {

    public static final String GENERIC_LOGIN_ERROR = "Invalid username and/or password.";

    public static final class LoginResult {
        public final boolean success;
        public final int role;
        public final String previousAttempt;        // null on first login
        public final String previousAttemptStatus;  // SUCCESS / FAILED
        public final int failedSinceLastSuccess;

        private LoginResult(boolean success, int role, String prevTime, String prevStatus, int failed) {
            this.success = success;
            this.role = role;
            this.previousAttempt = prevTime;
            this.previousAttemptStatus = prevStatus;
            this.failedSinceLastSuccess = failed;
        }

        static LoginResult denied() {
            return new LoginResult(false, 0, null, null, 0);
        }
    }

    private final SQLite sqlite;

    public Auth(SQLite sqlite) {
        this.sqlite = sqlite;
    }

    public LoginResult login(String username, char[] password) {
        try {
            if (!Validator.isValidUsername(username) || !Validator.isValidLoginPassword(password)) {
                sqlite.log("VALIDATION_FAIL", "NONE", "Login input rejected (invalid username or password format)");
                PasswordHasher.dummyVerify(password == null ? new char[0] : password);
                sqlite.log("AUTH_FAIL", "NONE", "Failed login: invalid input");
                return LoginResult.denied();
            }

            User user = sqlite.getUser(username);
            if (user == null) {
                PasswordHasher.dummyVerify(password);
                sqlite.log("AUTH_FAIL", username, "Failed login: unknown username");
                return LoginResult.denied();
            }

            boolean passwordOk = PasswordHasher.verify(password, user.getPassword());

            if (user.getRole() == AccessControl.DISABLED) {
                sqlite.log("AUTH_FAIL", username, "Failed login: account is disabled");
                return LoginResult.denied();
            }

            if (!passwordOk) {
                boolean lockedNow = sqlite.recordFailedLogin(username);
                sqlite.log("AUTH_FAIL", username, "Failed login: wrong password");
                if (lockedNow) {
                    sqlite.log("LOCKOUT", username, "Account disabled after " + SQLite.LOCKOUT_THRESHOLD
                        + " consecutive failed login attempts");
                }
                return LoginResult.denied();
            }

            if (AccessControl.homeFor(user.getRole()) == null) {
                sqlite.log("AUTH_FAIL", username, "Failed login: account has an invalid role");
                return LoginResult.denied();
            }

            if (!sqlite.recordSuccessfulLogin(username)) {
                return LoginResult.denied();
            }
            Session.start(user.getUsername(), user.getRole());
            sqlite.log("AUTH_SUCCESS", username, "Successful login");
            return new LoginResult(true, user.getRole(), user.getLastAttempt(),
                                   user.getLastAttemptStatus(), user.getFailedAttempts());
        } catch (Exception ex) {
            Session.clear();
            return LoginResult.denied();
        }
    }

    /** Returns null on success, or a user-facing reason on failure. */
    public String register(String username, char[] password, char[] confirm) {
        try {
            if (!Validator.isValidUsername(username)) {
                sqlite.log("VALIDATION_FAIL", "NONE", "Registration rejected: invalid username format");
                return Validator.usernamePolicyText();
            }
            if (!Validator.isValidNewPassword(password)) {
                sqlite.log("VALIDATION_FAIL", username, "Registration rejected: password does not meet policy");
                return Validator.passwordPolicyText();
            }
            if (confirm == null || !java.util.Arrays.equals(password, confirm)) {
                sqlite.log("VALIDATION_FAIL", username, "Registration rejected: passwords do not match");
                return "Passwords do not match.";
            }
            if (sqlite.usernameTaken(username)) {
                sqlite.log("NOTICE", username, "Registration rejected: username unavailable");
                return "That username is not available.";
            }
            if (!sqlite.addUser(username, new String(password), AccessControl.CLIENT)) {
                return "Registration failed. Please try again.";
            }
            sqlite.log("NOTICE", username, "User registered as Client (role 2)");
            return null;
        } catch (Exception ex) {
            return "Registration failed. Please try again.";
        }
    }

    /**
     * Confirms the logged-in user's password before a critical operation.
     * Failures count toward lockout; if the account gets locked, the user is logged out.
     */
    public boolean reauthenticate(char[] password) {
        try {
            if (!Session.isLoggedIn()) {
                return false;
            }
            String username = Session.getUsername();
            if (!Validator.isValidLoginPassword(password)) {
                sqlite.log("VALIDATION_FAIL", username, "Re-authentication input rejected");
            }
            User user = sqlite.getUser(username);
            if (user != null && user.getRole() > AccessControl.DISABLED
                    && Validator.isValidLoginPassword(password)
                    && PasswordHasher.verify(password, user.getPassword())) {
                sqlite.log("REAUTH_SUCCESS", username, "Re-authentication succeeded");
                return true;
            }
            boolean lockedNow = sqlite.recordFailedLogin(username);
            sqlite.log("REAUTH_FAIL", username, "Re-authentication failed");
            if (lockedNow) {
                sqlite.log("LOCKOUT", username, "Account disabled after " + SQLite.LOCKOUT_THRESHOLD
                    + " consecutive failed authentication attempts");
                Session.forceLogout();
            }
            return false;
        } catch (Exception ex) {
            return false;
        }
    }

    public void logout() {
        if (Session.isLoggedIn()) {
            sqlite.log("NOTICE", Session.getUsername(), "User logged out");
        }
        Session.clear();
    }
}
