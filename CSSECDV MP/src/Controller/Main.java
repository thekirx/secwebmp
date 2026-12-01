package Controller;

import View.Frame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {

    public SQLite sqlite;
    public Auth auth;
    private Frame frame;

    public static void main(String[] args) {
        new Main().init();
    }

    public void init(){
        // Initialize a driver object
        sqlite = new SQLite();
        // Create missing tables and add the security columns to older databases.
        sqlite.migrate();
        AccessControl.init(sqlite);
        auth = new Auth(sqlite);

        installFailsafe();

//        // ---- Reset the database with sample data (run once, then comment out again) ----
//        sqlite.dropHistoryTable();
//        sqlite.dropLogsTable();
//        sqlite.dropProductTable();
//        sqlite.dropUserTable();
//
//        sqlite.createHistoryTable();
//        sqlite.createLogsTable();
//        sqlite.createProductTable();
//        sqlite.createUserTable();
//
//        sqlite.addHistory("client1", "Antivirus", 1, "2019-04-03 14:30:00.000");
//        sqlite.addHistory("client2", "Firewall", 1, "2019-04-03 14:30:01.000");
//        sqlite.addHistory("client1", "Scanner", 1, "2019-04-03 14:30:02.000");
//
//        sqlite.addProduct("Antivirus", 5, 500.0);
//        sqlite.addProduct("Firewall", 3, 1000.0);
//        sqlite.addProduct("Scanner", 10, 100.0);
//
//        // Demo accounts. Passwords meet the policy and are stored as salted PBKDF2 hashes.
//        sqlite.addUser("admin",   "Admin@1234",   5);
//        sqlite.addUser("manager", "Manager@1234", 4);
//        sqlite.addUser("staff",   "Staff@1234",   3);
//        sqlite.addUser("client1", "Client1@1234", 2);
//        sqlite.addUser("client2", "Client2@1234", 2);

        // Initialize User Interface
        frame = new Frame();
        frame.init(this);
    }

    /**
     * Failsafe: any unhandled exception shows a generic message, ends the
     * session and returns the user to the unprivileged login screen.
     * No stack trace or exception detail is ever displayed.
     */
    private void installFailsafe() {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                sqlite.log("ERROR", Session.getUsername(), "Unexpected application error; session ended");
            } catch (Throwable ignored) {
                // nothing else we can do
            }
            SwingUtilities.invokeLater(() -> {
                try {
                    Session.forceLogout();
                    JOptionPane.showMessageDialog(frame,
                        "Something went wrong. You have been signed out for your security.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                } catch (Throwable ignored) {
                    // stay silent
                }
            });
        });
    }
}
