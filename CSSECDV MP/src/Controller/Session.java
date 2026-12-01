package Controller;

/**
 * Holds the currently authenticated user. There is only one user per running
 * application, so the session is kept in static state.
 * A cleared session (role 0) is the "unauthenticated" state and is denied
 * everything by AccessControl.
 */
public final class Session {

    private static String username = null;
    private static int role = 0;
    private static Runnable logoutHandler = null;

    private Session() {}

    static synchronized void start(String user, int userRole) {
        username = user;
        role = userRole;
    }

    public static synchronized void clear() {
        username = null;
        role = 0;
    }

    public static synchronized boolean isLoggedIn() {
        return username != null && role >= 2 && role <= 5;
    }

    public static synchronized String getUsername() {
        return username == null ? "NONE" : username;
    }

    public static synchronized int getRole() {
        return role;
    }

    /** The UI registers how to send the user back to the login screen. */
    public static synchronized void setLogoutHandler(Runnable handler) {
        logoutHandler = handler;
    }

    /** Ends the session and returns the UI to the unprivileged login panel. */
    public static void forceLogout() {
        Runnable handler;
        synchronized (Session.class) {
            clear();
            handler = logoutHandler;
        }
        if (handler != null) {
            handler.run();
        }
    }
}
