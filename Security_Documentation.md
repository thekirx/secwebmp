# SECURITY Svcs – Security Documentation, Access Control Matrix & Test Cases

As of 2026-11-26

The SECURITY Svcs Java Swing application (MVC, SQLite `database.db`) now enforces authentication, role-based authorization, reject-by-default validation, generic error handling and audit logging for every checklist item (2.1.1–2.5.4). New classes live in `src/Controller/`: `Auth`, `AccessControl`, `Session`, `Validator`, `PasswordHasher`; the UI helper `SecureUI` lives in `src/View/`.

---

## 1. Security Documentation (Table 4)

| Security Requirement / Issue | Added / Modified File/s | Vulnerability | Impact | Security Control |
|---|---|---|---|---|
| **2.1.1** Authentication required for all pages except Login and Register | `Login.java`, `Frame.java`, `Auth.java` (new), `Session.java` (new), `AccessControl.java` (new) | The LOGIN button called `frame.mainNav()` directly, so it opened the Home page without checking any credentials, and there was no concept of a logged-in user. | Anyone at the login screen could click LOGIN with empty fields and use every Admin, Manager, Staff and Client function. | `Auth.login()` verifies the username and password hash before `Session.start()` is ever called. `Frame.mainNav()` sends the user back to Login unless `Session.isLoggedIn()` is true and the role maps to a Home panel. `AccessControl.isAllowed()` returns false whenever there is no session, so every panel and action is denied. Logout and `Frame.loginNav()` call `Session.clear()` and empty all input fields. |
| **2.1.2** Authentication fails securely (default deny) | `Auth.java`, `PasswordHasher.java`, `SQLite.java` | The authentication path had no error handling, so a database or hashing error left the result undefined. | A failed DB connection or corrupted hash could let a login through or leave a stale session active. | Every `Auth` method is wrapped in try/catch that returns `LoginResult.denied()` and calls `Session.clear()`. `PasswordHasher.verify()` returns false on any exception or malformed hash. `SQLite.usernameTaken()` returns true (taken) on error. A user whose role is not 2–5 is denied. |
| **2.1.3** Store only cryptographically strong, one-way salted hashes | `PasswordHasher.java` (new), `SQLite.java`, `MgmtUser.java`, `Main.java`, `database.db` | Passwords were stored in plaintext in `users.password` and displayed in the Admin's Users table. | Anyone who copies `database.db` or opens the Users panel learns every password, including passwords users reuse on other systems. | PBKDF2-HMAC-SHA256 (`PBKDF2WithHmacSHA256`), 600,000 iterations, a 16-byte per-user salt from `SecureRandom`, 256-bit output, stored as `PBKDF2$iterations$salt$hash` (Base64). Verification recomputes the hash and compares with `MessageDigest.isEqual` (constant time). `getUsers()` no longer selects the password column and `MgmtUser` hides it. The demo database was re-seeded with hashed passwords. |
| **2.1.4** Generic authentication failure responses | `Auth.java`, `Login.java`, `PasswordHasher.java` | No feedback existed. Distinct messages such as "user not found" or "account locked" would reveal which usernames exist. | An attacker can enumerate valid usernames, then target them for guessing or deliberately lock them out. | Every failure (unknown user, wrong password, disabled account, invalid format, internal error) shows the same `Auth.GENERIC_LOGIN_ERROR`: "Invalid username and/or password." Unknown usernames still run `PasswordHasher.dummyVerify()` (same PBKDF2 cost), so response time does not reveal whether an account exists. |
| **2.1.5** Strict password policy at registration | `Validator.java` (new), `Auth.java`, `Register.java`, `MgmtUser.java` | Register accepted any password, including an empty one, and never compared PASSWORD with CONFIRM PASSWORD. | Weak passwords are guessed within the 5 allowed attempts or cracked quickly offline. | `Validator.isValidNewPassword()` requires at least one `[A-Z]`, one `[a-z]`, one `[0-9]` and one symbol `[^A-Za-z0-9]`, and allows only printable ASCII `\x21-\x7E` (no spaces). It is applied to registration and to the Admin's Change Password. The confirmation must match exactly (`Arrays.equals`). |
| **2.1.6** Minimum and maximum password length | `Validator.java`, `Auth.java` | There were no length limits. | Short passwords are easy to brute force. Very long inputs waste CPU in the hashing function (denial of service). | Passwords must be 8–64 characters (regex quantifier `{8,64}`), and usernames 3–20. Login rejects passwords longer than 64 characters before hashing. |
| **2.1.7** Password entry obscured in all UI components | `Login.java` + `Login.form`, `Register.java` + `Register.form`, `MgmtUser.java`, `SecureUI.java` (new) | Login and Register used `JTextField`, so passwords were shown in clear text. | Shoulder surfing and screen recording reveal passwords. | Every password input is a `JPasswordField`: login, register (twice), change password (twice) and the re-authentication prompt. The `.form` files were updated so NetBeans keeps the change. Passwords are read as `char[]` via `getPassword()`, wiped with `Arrays.fill` after use, and the fields are cleared after every attempt. |
| **2.1.8** Account lockout (Role 1) after exactly five consecutive failures | `SQLite.java` (`recordFailedLogin`, `unlockUser`, new columns), `Auth.java`, `MgmtUser.java` | There was no limit on login attempts. | Online brute-force guessing of any account. | The new `users.failed_attempts` column is incremented in a transaction on each failure. On the 5th consecutive failure the account's current role is saved to `prev_role` and its role is set to 1. A successful login resets the counter. Role 1 accounts are refused even with the correct password. Failed re-authentication also counts. A `LOCKOUT` log entry is written. The Admin's Unlock restores `prev_role` and resets the counter. |
| **2.1.9** Report timestamp and status of the last account use on successful login | `SQLite.java` (`last_attempt`, `last_attempt_status`), `Auth.java` (`LoginResult`), `Frame.java` (`loginAction`) | Users had no way to notice someone else trying to use their account. | Guessing or a successful compromise goes unnoticed. | Every attempt stores a timestamp and `SUCCESS` or `FAILED`. On a successful login, the previous values are read before they are overwritten and shown in a dialog together with the number of failed attempts since the last successful login. A first login is labelled as such. |
| **2.1.10** Re-authenticate before critical operations | `SecureUI.java` (`reauthenticate`), `Auth.java` (`reauthenticate`), `MgmtUser.java`, `MgmtLogs.java` | An unattended, logged-in Admin session could change passwords and roles with no further check. | Someone at an unlocked computer could take over accounts, escalate privileges or erase the audit trail. | Before Change Password, Edit Role, Lock/Unlock, Delete User or Clear Logs, the Admin must re-enter their own password in a `JPasswordField`. It is verified against the stored hash. Failures are logged as `REAUTH_FAIL` and count toward lockout; a lockout forces logout. |
| **2.2.1** Single site-wide component verifies authorization | `AccessControl.java` (new), all Home and Mgmt panels, `Frame.java` | No authorization existed anywhere in the code. | Every user had every privilege. | The `AccessControl.Permission` enum maps each feature to its allowed role codes. `isAllowed()` is used for UI visibility and `authorize()` for every action (it also logs denials). Every Home button, tab and management action calls this one class. Anything not explicitly allowed is denied. |
| **2.2.2** Application logic and UI visibility follow role descriptions | `AdminHome.java`, `ManagerHome.java`, `StaffHome.java`, `ClientHome.java`, `MgmtProduct.java`, `MgmtHistory.java`, `MgmtUser.java`, `MgmtLogs.java` | Every Home page showed the Users, Products, History and Logs tabs, all product buttons, and every user's purchase history. | A Client could manage users, read and clear logs, and see other customers' purchases (privilege escalation and data exposure). | `applyPermissions()` hides tabs the role may not use. `MgmtProduct` shows Purchase only to Clients and Add/Edit/Delete only to Staff, Manager and Admin. `MgmtHistory` loads `getHistoryByUser(Session user)` for Clients. Every handler re-checks `authorize()`, so hidden buttons are not the only defense. |
| **2.2.3** Authorization fails securely | `AccessControl.java`, `Session.java`, `Frame.java` | There was no error handling around access decisions. | An exception during a check could fall through to "allowed". | `isAllowed()` catches all exceptions and returns false. No session, role 0, role 1 and unknown roles hold no permissions. `homeFor()` returns null for unknown roles, and `mainNav()` then logs the user out. |
| **2.2.4** Users directed to the Home panel for their role | `Frame.java` (`mainNav`), `AccessControl.java` (`homeFor`) | After login the application showed whichever panel happened to be first, and all four Home buttons worked for everyone. | Users could open other roles' Home panels. | `mainNav()` opens exactly the Home panel returned by `homeFor(role)`. Clicking another role's Home button calls `authorize()`, which shows "Access denied" and logs `ACCESS_DENIED`. |
| **2.3.1** Validation failures cause total rejection (no sanitization) | `Validator.java`, `Auth.java`, `MgmtProduct.java`, `MgmtHistory.java`, `MgmtUser.java`, `SecureUI.java` | No input was validated. | Malicious or malformed data is stored: injection strings, negative stock, markup in names. | Anchored whitelist regexes (`^…$`, full match) for every field. Nothing is trimmed, escaped or "cleaned". On failure the action is cancelled, a reason is shown, a `VALIDATION_FAIL` log is written, and nothing is saved. |
| **2.3.2** Numerical data within established ranges | `Validator.java`, `SQLite.java`, `MgmtUser.java`, `MgmtProduct.java` | Role, stock, quantity and price were never range-checked. | A negative purchase quantity would raise stock; an out-of-range role code grants undefined privileges. | Role must be 1–5 (`isValidRole`, re-checked in `SQLite.addUser` and `updateRole`). Stock must be 0–9999, purchase quantity 1–9999, and price 0.01–999,999.99 with at most 2 decimals. A purchase uses `UPDATE … WHERE stock >= ?`, so stock can never go negative. |
| **2.3.3** Maximum character length on every input | `Validator.java` | No field had a length limit. | Database bloat and denial of service from huge inputs. | Maximum lengths: username 20, password 64, product name 50, search text 50, stock and quantity 4 digits, price 6 digits plus 2 decimals. All are enforced by regex quantifiers before any processing. |
| **2.3.4** Parameterized queries for all database interactions | `SQLite.java` (all methods) | `addUser`, `addHistory`, `addLogs`, `addProduct`, `removeUser` and `getProduct(name)` built SQL by joining strings. | SQL injection. For example, deleting a user named `' OR '1'='1` would delete every user, and registration input could alter queries. | Every value is bound with `PreparedStatement` (`setString`, `setInt`, `setDouble`). Only fixed DDL with no user input uses `Statement`. Connections and statements are closed with try-with-resources. |
| **2.4.1** No stack traces or debug information shown | `SQLite.java`, `History.java`, `Logs.java`, `MgmtLogs.java`, `Main.java` | The code called `System.out.print(ex)` and `ex.printStackTrace()` throughout and had a debug-mode toggle. | Table names, driver details and file paths are exposed, which helps an attacker craft attacks. | All catch blocks return a safe value (false, null or an empty list) without printing. `DEBUG_MODE` was removed and the debug button is hidden and denied. Models fall back to a blank timestamp instead of printing a stack trace. |
| **2.4.2** User-friendly, non-descriptive error messages | `SecureUI.java`, all Mgmt panels, `Main.java` | Errors were either silent or raw exception text. | Users get no feedback, or attackers learn the system's internals. | Fixed messages such as "The product could not be added. The name may already be in use." and "Something went wrong. You have been signed out for your security." No exception text ever reaches a dialog. |
| **2.4.3** Controller and database methods protected from crashes | `SQLite.java`, `Auth.java`, `MgmtHistory.java` | `MgmtHistory` threw a `NullPointerException` when a purchased product had been deleted. Multi-step updates had no transactions. | The application crashes (denial of service), or the data ends up half-updated. | Every `SQLite` and `Auth` method uses try/catch. Multi-step operations (`purchaseProduct`, `updateProduct`, `recordFailedLogin`) run in transactions with rollback. A missing product now shows "N/A" instead of crashing. |
| **2.4.4** Unrecoverable errors redirect to a safe, unprivileged panel | `Main.java` (`installFailsafe`), `Session.java` (`forceLogout`), `Frame.java` (`loginNav`) | An uncaught exception could leave the user on a privileged screen in an undefined state. | A privileged session survives an error state. | `Thread.setDefaultUncaughtExceptionHandler` logs `ERROR`, calls `Session.forceLogout()`, which runs `Frame.loginNav()` (clears the session and all fields, shows Login), then shows a generic dialog. |
| **2.5.1** Logs viewable and manageable only by the Administrator | `AccessControl.java` (`VIEW_LOGS`, `MANAGE_LOGS` = role 5), `MgmtLogs.java`, all Home panels | The Logs tab and Clear button were available to every role. | An attacker reads the audit trail or erases evidence. | Only role 5 holds `VIEW_LOGS` and `MANAGE_LOGS`. `MgmtLogs.init()` loads nothing for other roles. Clear requires re-authentication and writes a "Security logs cleared" entry afterwards. |
| **2.5.2** Timestamped log of input validation failures | `SecureUI.java` (`rejectInput`), `Auth.java`, `SQLite.java` (`log`) | Nothing was logged. | Probing for injection or malformed input goes unnoticed. | Event `VALIDATION_FAIL` records the user, which field or action failed, and a `yyyy-MM-dd HH:mm:ss.SSS` timestamp. Raw input is not stored, which prevents log injection and never records passwords. |
| **2.5.3** Timestamped log of successful and failed authentication | `Auth.java`, `SQLite.java` | Nothing was logged. | A brute-force attack in progress cannot be detected or investigated. | Events: `AUTH_SUCCESS`; `AUTH_FAIL` (with reason: unknown username, wrong password, disabled account, invalid input); `LOCKOUT`; `REAUTH_SUCCESS` and `REAUTH_FAIL`; logout (`NOTICE`). Passwords are never logged. |
| **2.5.4** Log attempts to exceed role privileges | `AccessControl.java` (`authorize`), `Frame.java`, all panels | Nothing was logged. | Privilege-escalation attempts go unnoticed. | Every denied `authorize()` call writes `ACCESS_DENIED` with the message "Role X attempted to access <resource>". For example, a Client clicking Admin Home is logged. |

Other changes:
- **Admin and Logs actions implemented:** Purchase, Add/Edit/Delete Product, Edit Role, Delete User, Lock/Unlock, Change Password and Clear Logs previously only printed to the console. Each is now implemented with the controls above.
- **Admin self-protection:** Admins cannot change the role of, lock or delete their own account.
- **Unique usernames:** uniqueness is checked case-insensitively, so `Admin` cannot be registered next to `admin`.
- **Self-contained distribution:** NetBeans' Clean and Build deletes the whole `dist/` folder, including `dist/database.db`, and does not restore it. A `-post-jar` target in `build.xml` now copies `database.db` into `dist/` after every build, so the distribution folder always runs on its own without a manual copy.
- **SQLite driver updated:** `sqlite-jdbc-3.23.1.jar` was replaced with `sqlite-jdbc-3.41.2.2.jar` (still Java 8 compatible) in the project folder, `dist/lib/` and `nbproject/project.properties`. The old driver has no native library for Apple Silicon Macs, so every database call failed there and the app denied all logins.

---

## 2. Access Control Matrix (Table 5)

| Feature / Resource | Unregistered | Disabled (1) | Client (2) | Staff (3) | Manager (4) | Admin (5) |
|---|---|---|---|---|---|---|
| Register a new account (Register page) | Yes | No | No | No | No | No |
| Log in and reach a Home page | No | No | Yes | Yes | Yes | Yes |
| Admin Home panel | No | No | No | No | No | Yes |
| Manager Home panel | No | No | No | No | Yes | No |
| Staff Home panel | No | No | No | Yes | No | No |
| Client Home panel | No | No | Yes | No | No | No |
| View product list | No | No | Yes | Yes | Yes | No |
| Purchase product | No | No | Yes | No | No | No |
| Add product | No | No | No | Yes | Yes | No |
| Edit product | No | No | No | Yes | Yes | No |
| Delete product | No | No | No | Yes | Yes | No |
| View own purchase history only | No | No | Yes | No | No | No |
| View all users' purchase history | No | No | No | No | Yes | No |
| Search / reload purchase history | No | No | Yes (own) | No | Yes | No |
| View user list | No | No | No | No | No | Yes |
| Edit user role | No | No | No | No | No | Yes |
| Lock / unlock user | No | No | No | No | No | Yes |
| Delete user | No | No | No | No | No | Yes |
| Change a user's password | No | No | No | No | No | Yes |
| View security logs | No | No | No | No | No | Yes |
| Clear security logs | No | No | No | No | No | Yes |
| Debug mode | No | No | No | No | No | No |
| Log out | No | No | Yes | Yes | Yes | Yes |

- **Role 1:** Disabled accounts are refused at login even with the correct password, so they hold no permissions.
- **Admin (5):** limited to managing users and security logs, as the role description states. The Admin has no Products or History tab and holds no product or purchase-history permission (least privilege).

---

## 3. Test Cases (Table 6)

The checklist item each test proves is shown in brackets. The tests run in this order on a fresh copy of `dist/`. `Demo_Script_Full_20min.md` follows them step by step, and `Demo_Script.md` shows every checklist item in a 15-minute recording.

| Control Group | Test Scenario | Expected Outcome |
|---|---|---|
| Authentication | [1.1] Log in as `admin`, `manager`, `staff` and `client1` with their demo passwords. | Each account logs in: role 5, 4, 3 and 2. |
| Authentication | [2.1.1] Start the app and look at the first screen. | Only the Login page is shown, with just the LOGIN and REGISTER buttons. No Home page or data is reachable without logging in. |
| Authentication | [2.1.4] Click LOGIN with empty username and password. | "Invalid username and/or password." User stays on Login; `VALIDATION_FAIL` and `AUTH_FAIL` logged. |
| Authentication | [2.1.4] Log in as `admin` with a wrong password. | Same generic message; `AUTH_FAIL` "wrong password" logged. |
| Authentication | [2.1.4] Log in with a username that does not exist (`ghost`). | Same generic message, with no noticeable difference in response time; `AUTH_FAIL` "unknown username" logged. |
| Authentication | [2.1.7] Type a password on Login, on Register (both fields) and in a re-authentication prompt. | Characters show as dots in every password field. Fields are cleared after each attempt. |
| Authentication | [2.1.5] Register `demo1` with password `password` in both fields, then with `Password1` (no symbol). | Both rejected with the policy text (uppercase, lowercase, digit, symbol, 8–64 characters, no spaces). Each rule is checked separately. No account created; `VALIDATION_FAIL` logged. |
| Authentication | [2.1.6] Register `demo1` with `Ab1!` (too short), then with the 70-character password `Aa1!` followed by 66 `x` characters (too long). | Both rejected with the policy text. |
| Authentication | [2.1.5] Register `demo1` with PASSWORD `Demo@1234` and CONFIRM PASSWORD `Demo@9999`. | "Passwords do not match."; nothing saved. |
| Authentication | [2.1.5] Register `demo1` with `Demo@1234` in both fields. | "Registration successful. You may now log in."; the new account has role 2 (Client). |
| Authentication | Register `DEMO1` after `demo1` exists. | "That username is not available." |
| Authentication | [2.1.8] Log in as `client2` with a wrong password five times in a row. | The message is always the same generic text. After the 5th attempt, `client2` is set to role 1; `LOCKOUT` logged. |
| Authentication | [2.1.8] Log in as the locked `client2` with the correct password. | Same generic failure; `AUTH_FAIL` "account is disabled" logged. |
| Authentication | [2.1.9] Log in as `client1` with a wrong password once, then with the correct password. | Client Home opens. A dialog shows the last attempt's timestamp, status `FAILED`, and "Failed attempts since your last successful login: 1". |
| Authentication | [2.1.3] In `dist/`, run `sqlite3 database.db "SELECT username, password FROM users;"`. | Every password starts with `PBKDF2$600000$` followed by a per-user salt and hash. No plain-text password is stored. |
| Authentication | [2.1.10] As Admin, Change Password for `demo1` and enter a wrong password at the "CONFIRM IDENTITY" prompt. | "Incorrect password. The action was cancelled."; `REAUTH_FAIL` logged; password unchanged. Repeating with the correct admin password shows "Password changed." |
| Authentication | [2.1.2] Close the app. In `dist/`, rename `database.db` to `database.bak`, start the app, and log in as `admin` with the correct password. Then close the app, delete the new empty `database.db`, and rename `database.bak` back to `database.db`. | Login fails with the generic message instead of letting the user in. No crash and no technical error. |
| Authorization | [2.2.4] Log in as each of the 4 demo roles. | Each lands on its own Home page only: `admin` → Admin Home, `manager` → Manager Home, `staff` → Staff Home, `client1` → Client Home. |
| Authorization | [2.2.2] As `client1`, look at the tabs and open Products. | Only the Products and History tabs are shown. Only the PURCHASE button is visible; no ADD, EDIT or DELETE. |
| Authorization | [2.2.2] As `client1`, purchase 1 Antivirus, then open History. | "Purchase successful."; Antivirus stock drops by 1. History lists only `client1`'s purchases. |
| Authorization | [2.2.2] As `staff`, look at the tabs and open Products. | Only the Products tab is shown, with ADD, EDIT and DELETE and no PURCHASE. |
| Authorization | [2.2.2] As `staff`, add `Demo Item` (stock 5, price 9.99), edit it to stock 7, then delete it. | "Product added.", "Product updated." and "Product deleted." The table updates after each step. |
| Authorization | [2.2.2] As `manager`, look at the tabs and open History. | Only the Products and History tabs are shown. History lists every user's purchases. |
| Authorization | [2.2.2] As `admin`, look at the tabs. | Only the Users and Logs tabs are shown. The Admin has no Products or History tab (least privilege). |
| Authorization | [2.2.2] As `admin`, open Users. | Columns are Username, Role and Locked. No password column is shown. |
| Authorization | [2.2.2] As `admin`, Unlock `client2` (re-authenticate with the admin password), then log in as `client2`. | `client2` goes from role 1 back to role 2 and can log in again. |
| Authorization | [2.2.2] As `admin`, Edit Role of `demo1` to `3-STAFF` (with re-authentication), then log in as `demo1`. | `demo1` shows role 3 and now lands on Staff Home. |
| Authorization | [2.2.2] As `admin`, select `admin` and try Edit Role, Lock/Unlock or Delete. | "You cannot perform this action on your own account." |
| Authorization | [2.2.3, 2.5.4] As `client1`, click "Admin Home", "Manager Home" and "Staff Home" in the sidebar. | Each shows "Access denied. You do not have permission to open this page." The user stays on Client Home. `ACCESS_DENIED` "Role 2 attempted to access …" is logged for each. |
| Authorization | [2.2.3, 2.5.4] As `staff`, click "Manager Home"; as `manager`, click "Admin Home". | "Access denied." each time; `ACCESS_DENIED` logged with the user's role. |
| Authorization | [2.2.1] Open `src/Controller/AccessControl.java`. | One `Permission` list maps every feature to its roles. Every panel and button calls `AccessControl.authorize()` before acting. |
| Data Validation | [2.3.1] As `staff`, add a product named `<script>`. | Rejected, not cleaned: "Product name must be 1-50 letters/digits, single spaces between words."; `VALIDATION_FAIL` logged; nothing added. |
| Data Validation | [2.3.2] As `staff`, add a product with stock `-5`, then with price `abc`. | "Stock must be a whole number from 0 to 9999." and "Price must be from 0.01 to 999999.99 with at most 2 decimal places." Nothing added. |
| Data Validation | [2.3.2] As `client1`, purchase quantity `0`, then `99999`. | Both rejected: "Quantity must be a whole number from 1 to 9999." |
| Data Validation | [2.3.2] As `admin`, open Edit Role. | The role can only be picked from the fixed list `1-DISABLED` to `5-ADMIN`. The value is checked again to be from 1 to 5 before saving. |
| Data Validation | [2.3.3] Register with a 21-character username (`abcdefghijklmnopqrstu`). | "Username must be 3-20 letters or digits only." |
| Data Validation | [2.3.3] As `staff`, add a product with a 51-character name. | Rejected with the product name message (maximum 50 characters). |
| Data Validation | [2.3.4] Log in with username `admin' OR '1'='1` and any password. | Rejected with the generic message; no SQL runs with that input. All queries in `SQLite.java` are `PreparedStatement`s. |
| Data Validation | [2.3.4] As `manager`, search history with `' OR 1=1 --`. | "Search must be 1-50 letters/digits, single spaces between words."; `VALIDATION_FAIL` logged. |
| Error Handling | [2.4.1] As `admin`, open Logs. | The "ENABLE/DISABLE DEBUG MODE" button is not shown. No screen in the app shows a stack trace. |
| Error Handling | [2.4.2] As `client1`, purchase 50 Firewall (only 3 in stock). | "The purchase could not be completed. Please check the available stock."; stock unchanged; no SQL or Java error text. |
| Error Handling | [2.4.3] As `staff`, delete the product "Scanner", then as `manager` open History. | History rows for Scanner show price and total "N/A". The application keeps running. |
| Error Handling | [2.4.4] Open `Main.installFailsafe()` in `src/Controller/Main.java`. | Any unhandled exception logs `ERROR`, ends the session, shows "Something went wrong. You have been signed out for your security." and returns to the Login page. |
| Logging | [2.5.1] Log in as `client1`, `staff` and `manager` and look for a Logs tab. | No Logs tab for any of them. Only `admin` sees Logs. |
| Logging | [2.5.2, 2.5.3, 2.5.4] As `admin`, open Logs after the tests above. | Entries for `AUTH_SUCCESS`, `AUTH_FAIL`, `LOCKOUT`, `VALIDATION_FAIL`, `ACCESS_DENIED`, `REAUTH_SUCCESS`, `REAUTH_FAIL` and `NOTICE`, each with a timestamp, newest first. |
| Logging | [2.5.1] As `admin`, click CLEAR, confirm, and re-authenticate. | The log list contains only the new "Security logs cleared" entry by `admin`. |

---

## 4. Demo Setup (pre-demo accounts, checklist 1.1)

| Username | Role | Lands on |
|---|---|---|
| `admin` | 5 – Administrator | Admin Home |
| `manager` | 4 – Manager | Manager Home |
| `staff` | 3 – Staff | Staff Home |
| `client1` | 2 – Client | Client Home |
| `client2` | 2 – Client | Client Home |

- **Passwords:** listed in the commented seed block in `src/Controller/Main.java`. Each meets the password policy and is stored only as a PBKDF2 hash in `database.db`.
- **Running it:**
  - The distribution is `dist/CSSECDV.jar` with `dist/lib/sqlite-jdbc-3.41.2.2.jar` and `dist/database.db`.
  - Run `java -jar CSSECDV.jar` from inside `dist/`, so the app finds `database.db`.
  - In NetBeans, Clean and Build rebuilds `dist/`. The `-post-jar` target in `build.xml` copies `database.db` into `dist/` automatically, and NetBeans copies the driver into `dist/lib/`.
- **Platform note:** `sqlite-jdbc-3.41.2.2.jar` includes native libraries for Windows, Linux and both Intel and Apple Silicon Macs.
- **Resetting the database:** uncomment the seed block in `Main.java`, run once, then comment it out again.
