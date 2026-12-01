package Controller;

import java.util.Arrays;

/**
 * Single site-wide authorization component. Every panel and action asks this
 * class before doing anything. Unknown roles, missing sessions and errors are
 * all treated as "deny".
 *
 * Role codes: 5 Admin, 4 Manager, 3 Staff, 2 Client, 1 Disabled.
 */
public final class AccessControl {

    public static final int ADMIN = 5;
    public static final int MANAGER = 4;
    public static final int STAFF = 3;
    public static final int CLIENT = 2;
    public static final int DISABLED = 1;

    public enum Permission {
        ADMIN_HOME("Admin Home panel", ADMIN),
        MANAGER_HOME("Manager Home panel", MANAGER),
        STAFF_HOME("Staff Home panel", STAFF),
        CLIENT_HOME("Client Home panel", CLIENT),

        VIEW_PRODUCTS("Products list", CLIENT, STAFF, MANAGER),
        PURCHASE_PRODUCT("Purchase product", CLIENT),
        MANAGE_PRODUCTS("Add/Edit/Delete product", STAFF, MANAGER),

        VIEW_OWN_HISTORY("Own purchase history", CLIENT),
        VIEW_ALL_HISTORY("All purchase history", MANAGER),

        MANAGE_USERS("User management", ADMIN),
        VIEW_LOGS("Security logs", ADMIN),
        MANAGE_LOGS("Clear security logs", ADMIN);

        private final String label;
        private final int[] roles;

        Permission(String label, int... roles) {
            this.label = label;
            this.roles = roles;
        }

        public String getLabel() {
            return label;
        }
    }

    private static SQLite sqlite;

    private AccessControl() {}

    public static void init(SQLite db) {
        sqlite = db;
    }

    /** Silent check, for deciding what UI to show. */
    public static boolean isAllowed(Permission permission) {
        try {
            if (permission == null || !Session.isLoggedIn()) {
                return false;
            }
            int role = Session.getRole();
            return Arrays.stream(permission.roles).anyMatch(r -> r == role);
        } catch (Exception ex) {
            return false;
        }
    }

    /** Enforcing check, for actions. Logs every denied attempt. */
    public static boolean authorize(Permission permission) {
        boolean allowed = isAllowed(permission);
        if (!allowed) {
            logViolation(permission == null ? "unknown resource" : permission.getLabel());
        }
        return allowed;
    }

    /** True if the user may use at least one of the given permissions. */
    public static boolean isAllowedAny(Permission... permissions) {
        for (Permission p : permissions) {
            if (isAllowed(p)) {
                return true;
            }
        }
        return false;
    }

    public static boolean authorizeAny(Permission... permissions) {
        if (isAllowedAny(permissions)) {
            return true;
        }
        logViolation(permissions.length > 0 ? permissions[0].getLabel() : "unknown resource");
        return false;
    }

    private static void logViolation(String resource) {
        if (sqlite != null) {
            sqlite.log("ACCESS_DENIED", Session.getUsername(),
                "Role " + Session.getRole() + " attempted to access " + resource);
        }
    }

    /** The Home panel a role is allowed to land on, or null for none. */
    public static Permission homeFor(int role) {
        switch (role) {
            case ADMIN: return Permission.ADMIN_HOME;
            case MANAGER: return Permission.MANAGER_HOME;
            case STAFF: return Permission.STAFF_HOME;
            case CLIENT: return Permission.CLIENT_HOME;
            default: return null;
        }
    }
}
