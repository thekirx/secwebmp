package View;

import Controller.Auth;
import Controller.PasswordHasher;
import Controller.SQLite;
import Controller.Session;
import java.awt.Component;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;

/**
 * Shared UI helpers so every panel uses the same generic messages,
 * validation-failure logging and re-authentication prompt.
 */
final class SecureUI {

    private static Auth auth;
    private static SQLite sqlite;

    private SecureUI() {}

    static void init(Auth a, SQLite db) {
        auth = a;
        sqlite = db;
    }

    static void denied(Component parent) {
        JOptionPane.showMessageDialog(parent, "Access denied.", "Access Denied", JOptionPane.WARNING_MESSAGE);
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Logs a rejected input and tells the user why, without echoing the input. */
    static void rejectInput(Component parent, String logDescription, String userMessage) {
        if (sqlite != null) {
            sqlite.log("VALIDATION_FAIL", Session.getUsername(), logDescription);
        }
        JOptionPane.showMessageDialog(parent, userMessage, "Invalid Input", JOptionPane.ERROR_MESSAGE);
    }

    static void audit(String event, String description) {
        if (sqlite != null) {
            sqlite.log(event, Session.getUsername(), description);
        }
    }

    /** Asks the logged-in user for their own password before a critical action. */
    static boolean reauthenticate(Component parent, String action) {
        if (auth == null || !Session.isLoggedIn()) {
            return false;
        }
        JPasswordField field = new JPasswordField();
        Object[] message = {"Re-enter YOUR password to " + action + ":", field};
        int result = JOptionPane.showConfirmDialog(parent, message, "CONFIRM IDENTITY",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            PasswordHasher.wipe(field.getPassword());
            return false;
        }
        char[] password = field.getPassword();
        try {
            boolean ok = auth.reauthenticate(password);
            if (!ok && Session.isLoggedIn()) {
                error(parent, "Incorrect password. The action was cancelled.");
            }
            return ok;
        } finally {
            PasswordHasher.wipe(password);
            field.setText("");
        }
    }
}
