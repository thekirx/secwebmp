package Controller;

import Model.History;
import Model.Logs;
import Model.Product;
import Model.User;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * Database access. Every query that takes a value uses a PreparedStatement.
 * Errors are never printed or shown: methods return false / null / an empty
 * list instead, and callers show a generic message.
 */
public class SQLite {

    public static final int LOCKOUT_THRESHOLD = 5;

    String driverURL = "jdbc:sqlite:" + "database.db";

    private Connection connect() throws Exception {
        return DriverManager.getConnection(driverURL);
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
    }

    // ------------------------------------------------------------------ schema

    public void createNewDatabase() {
        try (Connection conn = connect()) {
            conn.getMetaData();
        } catch (Exception ex) {
            // ignored: generic failure
        }
    }

    private boolean executeDDL(String sql) {
        try (Connection conn = connect();
            Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public void createHistoryTable() {
        executeDDL("CREATE TABLE IF NOT EXISTS history (\n"
            + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
            + " username TEXT NOT NULL,\n"
            + " name TEXT NOT NULL,\n"
            + " stock INTEGER DEFAULT 0,\n"
            + " timestamp TEXT NOT NULL\n"
            + ");");
    }

    public void createLogsTable() {
        executeDDL("CREATE TABLE IF NOT EXISTS logs (\n"
            + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
            + " event TEXT NOT NULL,\n"
            + " username TEXT NOT NULL,\n"
            + " desc TEXT NOT NULL,\n"
            + " timestamp TEXT NOT NULL\n"
            + ");");
    }

    public void createProductTable() {
        executeDDL("CREATE TABLE IF NOT EXISTS product (\n"
            + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
            + " name TEXT NOT NULL UNIQUE,\n"
            + " stock INTEGER DEFAULT 0,\n"
            + " price REAL DEFAULT 0.00\n"
            + ");");
    }

    public void createUserTable() {
        executeDDL("CREATE TABLE IF NOT EXISTS users (\n"
            + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
            + " username TEXT NOT NULL UNIQUE,\n"
            + " password TEXT NOT NULL,\n"
            + " role INTEGER DEFAULT 2,\n"
            + " locked INTEGER DEFAULT 0,\n"
            + " failed_attempts INTEGER DEFAULT 0,\n"
            + " last_attempt TEXT,\n"
            + " last_attempt_status TEXT,\n"
            + " prev_role INTEGER\n"
            + ");");
    }

    /** Creates missing tables and adds the security columns to older databases. */
    public void migrate() {
        createHistoryTable();
        createLogsTable();
        createProductTable();
        createUserTable();

        Set<String> columns = new HashSet<>();
        try (Connection conn = connect();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("PRAGMA table_info(users)")) {
            while (rs.next()) {
                columns.add(rs.getString("name"));
            }
        } catch (Exception ex) {
            return;
        }
        if (!columns.contains("failed_attempts")) {
            executeDDL("ALTER TABLE users ADD COLUMN failed_attempts INTEGER DEFAULT 0");
        }
        if (!columns.contains("last_attempt")) {
            executeDDL("ALTER TABLE users ADD COLUMN last_attempt TEXT");
        }
        if (!columns.contains("last_attempt_status")) {
            executeDDL("ALTER TABLE users ADD COLUMN last_attempt_status TEXT");
        }
        if (!columns.contains("prev_role")) {
            executeDDL("ALTER TABLE users ADD COLUMN prev_role INTEGER");
        }
    }

    public void dropHistoryTable() {
        executeDDL("DROP TABLE IF EXISTS history;");
    }

    public void dropLogsTable() {
        executeDDL("DROP TABLE IF EXISTS logs;");
    }

    public void dropProductTable() {
        executeDDL("DROP TABLE IF EXISTS product;");
    }

    public void dropUserTable() {
        executeDDL("DROP TABLE IF EXISTS users;");
    }

    // ------------------------------------------------------------------ logs

    public boolean addLogs(String event, String username, String desc, String timestamp) {
        String sql = "INSERT INTO logs(event,username,desc,timestamp) VALUES(?,?,?,?)";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, event);
            ps.setString(2, username == null ? "NONE" : username);
            ps.setString(3, desc);
            ps.setString(4, timestamp);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Timestamped audit entry. */
    public boolean log(String event, String username, String desc) {
        return addLogs(event, username, desc, now());
    }

    public ArrayList<Logs> getLogs() {
        String sql = "SELECT id, event, username, desc, timestamp FROM logs ORDER BY id DESC";
        ArrayList<Logs> logs = new ArrayList<>();
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                logs.add(new Logs(rs.getInt("id"),
                                  rs.getString("event"),
                                  rs.getString("username"),
                                  rs.getString("desc"),
                                  rs.getString("timestamp")));
            }
        } catch (Exception ex) {
            // return what we have
        }
        return logs;
    }

    public boolean clearLogs() {
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement("DELETE FROM logs")) {
            ps.executeUpdate();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    // ------------------------------------------------------------------ history

    public boolean addHistory(String username, String name, int stock, String timestamp) {
        String sql = "INSERT INTO history(username,name,stock,timestamp) VALUES(?,?,?,?)";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, name);
            ps.setInt(3, stock);
            ps.setString(4, timestamp);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    public ArrayList<History> getHistory() {
        return queryHistory("SELECT id, username, name, stock, timestamp FROM history ORDER BY id DESC", null);
    }

    public ArrayList<History> getHistoryByUser(String username) {
        return queryHistory("SELECT id, username, name, stock, timestamp FROM history WHERE username = ? ORDER BY id DESC", username);
    }

    private ArrayList<History> queryHistory(String sql, String username) {
        ArrayList<History> histories = new ArrayList<>();
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            if (username != null) {
                ps.setString(1, username);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    histories.add(new History(rs.getInt("id"),
                                              rs.getString("username"),
                                              rs.getString("name"),
                                              rs.getInt("stock"),
                                              rs.getString("timestamp")));
                }
            }
        } catch (Exception ex) {
            // return what we have
        }
        return histories;
    }

    // ------------------------------------------------------------------ products

    public boolean addProduct(String name, int stock, double price) {
        String sql = "INSERT INTO product(name,stock,price) VALUES(?,?,?)";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, stock);
            ps.setDouble(3, price);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Updates a product; a rename is carried over to past purchase history. */
    public boolean updateProduct(String oldName, String newName, int stock, double price) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE product SET name=?, stock=?, price=? WHERE name=?");
                PreparedStatement ph = conn.prepareStatement("UPDATE history SET name=? WHERE name=?")) {
                ps.setString(1, newName);
                ps.setInt(2, stock);
                ps.setDouble(3, price);
                ps.setString(4, oldName);
                if (ps.executeUpdate() != 1) {
                    conn.rollback();
                    return false;
                }
                ph.setString(1, newName);
                ph.setString(2, oldName);
                ph.executeUpdate();
                conn.commit();
                return true;
            } catch (Exception ex) {
                conn.rollback();
                return false;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean deleteProduct(String name) {
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement("DELETE FROM product WHERE name=?")) {
            ps.setString(1, name);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Atomically reduces stock and records the purchase. Fails if stock is too low. */
    public boolean purchaseProduct(String username, String name, int quantity) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE product SET stock = stock - ? WHERE name = ? AND stock >= ?");
                PreparedStatement ph = conn.prepareStatement("INSERT INTO history(username,name,stock,timestamp) VALUES(?,?,?,?)")) {
                ps.setInt(1, quantity);
                ps.setString(2, name);
                ps.setInt(3, quantity);
                if (ps.executeUpdate() != 1) {
                    conn.rollback();
                    return false;
                }
                ph.setString(1, username);
                ph.setString(2, name);
                ph.setInt(3, quantity);
                ph.setString(4, now());
                ph.executeUpdate();
                conn.commit();
                return true;
            } catch (Exception ex) {
                conn.rollback();
                return false;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    public ArrayList<Product> getProduct() {
        String sql = "SELECT id, name, stock, price FROM product";
        ArrayList<Product> products = new ArrayList<>();
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(new Product(rs.getInt("id"),
                                         rs.getString("name"),
                                         rs.getInt("stock"),
                                         rs.getFloat("price")));
            }
        } catch (Exception ex) {
            // return what we have
        }
        return products;
    }

    /** Returns null if the product does not exist. */
    public Product getProduct(String name) {
        String sql = "SELECT name, stock, price FROM product WHERE name = ?";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Product(rs.getString("name"), rs.getInt("stock"), rs.getFloat("price"));
                }
            }
        } catch (Exception ex) {
            // fall through
        }
        return null;
    }

    // ------------------------------------------------------------------ users

    /** Registers a client (role 2). The password is hashed here. */
    public boolean addUser(String username, String password) {
        return addUser(username, password, AccessControl.CLIENT);
    }

    /** Adds a user with the given role. The password is hashed here. */
    public boolean addUser(String username, String password, int role) {
        if (!Validator.isValidRole(role) || usernameTaken(username)) {
            return false;
        }
        String sql = "INSERT INTO users(username,password,role) VALUES(?,?,?)";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, PasswordHasher.hash(password.toCharArray()));
            ps.setInt(3, role);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Case-insensitive, so "Admin" can't be registered next to "admin". */
    public boolean usernameTaken(String username) {
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM users WHERE username = ? COLLATE NOCASE")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception ex) {
            return true;   // fail closed: treat as taken
        }
    }

    /** All users, without password hashes. */
    public ArrayList<User> getUsers() {
        String sql = "SELECT id, username, role, locked FROM users";
        ArrayList<User> users = new ArrayList<>();
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(new User(rs.getInt("id"),
                                   rs.getString("username"),
                                   "",
                                   rs.getInt("role"),
                                   rs.getInt("locked")));
            }
        } catch (Exception ex) {
            // return what we have
        }
        return users;
    }

    /** Full user record including hash and login tracking, or null. */
    public User getUser(String username) {
        String sql = "SELECT id, username, password, role, locked, failed_attempts, last_attempt, last_attempt_status "
                   + "FROM users WHERE username = ?";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User u = new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"),
                                      rs.getInt("role"), rs.getInt("locked"));
                    u.setFailedAttempts(rs.getInt("failed_attempts"));
                    u.setLastAttempt(rs.getString("last_attempt"));
                    u.setLastAttemptStatus(rs.getString("last_attempt_status"));
                    return u;
                }
            }
        } catch (Exception ex) {
            // fall through
        }
        return null;
    }

    /**
     * Records a failed attempt and disables the account (role 1) on the
     * LOCKOUT_THRESHOLD-th consecutive failure. Returns true if this call locked it.
     */
    public boolean recordFailedLogin(String username) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement inc = conn.prepareStatement(
                     "UPDATE users SET failed_attempts = failed_attempts + 1, last_attempt = ?, last_attempt_status = 'FAILED' WHERE username = ?");
                 PreparedStatement lock = conn.prepareStatement(
                     "UPDATE users SET prev_role = role, role = 1 WHERE username = ? AND role > 1 AND failed_attempts >= ?")) {
                inc.setString(1, now());
                inc.setString(2, username);
                inc.executeUpdate();
                lock.setString(1, username);
                lock.setInt(2, LOCKOUT_THRESHOLD);
                boolean locked = lock.executeUpdate() == 1;
                conn.commit();
                return locked;
            } catch (Exception ex) {
                conn.rollback();
                return false;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean recordSuccessfulLogin(String username) {
        String sql = "UPDATE users SET failed_attempts = 0, last_attempt = ?, last_attempt_status = 'SUCCESS' WHERE username = ?";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, now());
            ps.setString(2, username);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Sets a role. Disabling remembers the old role; re-enabling clears the failed counter. */
    public boolean updateRole(String username, int role) {
        if (!Validator.isValidRole(role)) {
            return false;
        }
        String sql = role == AccessControl.DISABLED
            ? "UPDATE users SET prev_role = CASE WHEN role > 1 THEN role ELSE prev_role END, role = ? WHERE username = ?"
            : "UPDATE users SET role = ?, failed_attempts = 0 WHERE username = ?";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, role);
            ps.setString(2, username);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    /** Re-enables a disabled account with its previous role (client if unknown). */
    public boolean unlockUser(String username) {
        String sql = "UPDATE users SET role = COALESCE(prev_role, 2), prev_role = NULL, failed_attempts = 0 "
                   + "WHERE username = ? AND role = 1";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean changePassword(String username, char[] newPassword) {
        String sql = "UPDATE users SET password = ? WHERE username = ?";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, PasswordHasher.hash(newPassword));
            ps.setString(2, username);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean removeUser(String username) {
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
            ps.setString(1, username);
            return ps.executeUpdate() == 1;
        } catch (Exception ex) {
            return false;
        }
    }
}
