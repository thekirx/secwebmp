# SECURITY Svcs – Demo Recording Script (3 Presenters, 15 minutes max)

Target time is about 13 minutes. Each presenter does two things:

1. **Shows the changed files** for their part in NetBeans, pointing at the exact lines listed.
2. **Gives a short live demo** of the key behaviour only.

| Presenter | Part | About |
|---|---|---|
| 1 | Changed-files overview, Authentication (2.1), accounts (1.1) | 5 minutes |
| 2 | Authorization (2.2), Data Validation (2.3) | 4½ minutes |
| 3 | Error Handling (2.4), Logging (2.5), fail-secure test (2.1.2) | 3½ minutes |

Every checklist item (1.1.1–2.5.4) is still covered, either in the code or in the app. Run the steps in order, because each one sets up the next.

---

## Before recording (10 minutes)

1. Unzip the submission and open `CSSECDV MP/dist`. It must contain `CSSECDV.jar`, `lib/sqlite-jdbc-3.41.2.2.jar` and `database.db`.
2. Back up the database: copy `database.db` to `database.clean.db`.
3. Open the `CSSECDV MP` project in NetBeans. Expand `Source Packages` → `Controller`, `Model` and `View`, so the file tree is visible.
4. Open a terminal in `dist` and run `java -version`. It must show version 8 or newer.
5. Start the app from inside `dist`: double-click `CSSECDV.jar`, or run `java -jar CSSECDV.jar`.
6. Set up the screen recorder to capture the screen and the microphone. Do one rehearsal, then restore the database (see "After recording").

**Accounts:**

| Username | Password | Role |
|---|---|---|
| `admin` | `Admin@1234` | 5 – Administrator |
| `manager` | `Manager@1234` | 4 – Manager |
| `staff` | `Staff@1234` | 3 – Staff |
| `client1` | `Client1@1234` | 2 – Client |
| `client2` | `Client2@1234` | 2 – Client |

To jump to a line in NetBeans, press **Ctrl+G** (**Cmd+L** on Mac) and type the line number.

---

## Changed files (shown in the opening)

| File | Status | What changed |
|---|---|---|
| `Controller/AccessControl.java` | New | Single site-wide authorization check, with one permission list for all roles |
| `Controller/Auth.java` | New | Login, registration, lockout and re-authentication |
| `Controller/PasswordHasher.java` | New | PBKDF2 salted password hashing |
| `Controller/Session.java` | New | The logged-in user. Cleared on logout or error |
| `Controller/Validator.java` | New | Whitelist validation, ranges, maximum lengths, password policy |
| `View/SecureUI.java` | New | Shared generic messages, validation logging, re-authentication prompt |
| `Controller/SQLite.java` | Modified | PreparedStatements everywhere, lockout columns, no error output |
| `Controller/Main.java` | Modified | Global failsafe for unexpected errors |
| `Model/User.java` | Modified | Lockout and last-login fields |
| `Model/History.java`, `Model/Logs.java` | Modified | Bad timestamps show blank instead of a stack trace |
| `View/Frame.java` | Modified | Role-based Home routing, last-login message |
| `View/Login.java` + `Login.form`, `View/Register.java` + `Register.form` | Modified | Masked password fields, generic messages |
| `View/AdminHome`, `ManagerHome`, `StaffHome`, `ClientHome` (`.java`) | Modified | Tabs shown by role |
| `View/MgmtUser`, `MgmtProduct`, `MgmtHistory`, `MgmtLogs` (`.java`) | Modified | Authorization on every button, validation, re-authentication, debug removed |
| `build.xml`, `nbproject/project.properties`, `sqlite-jdbc-3.41.2.2.jar` | Modified | Database copied into `dist` on build. Newer SQLite driver |
| `database.db` | Modified | Hashed passwords, lockout columns, demo accounts |

---

## Presenter 1 – Changed Files and Authentication (about 5 minutes)

**Opening:** "We secured the SECURITY Svcs app against the whole checklist. Here's what we changed, then a short demo of each control."

| # | Do this | The app or screen shows | Say | Item |
|---|---|---|---|---|
| 1.1 | In NetBeans, show the file tree. Point at the 6 new files: `AccessControl`, `Auth`, `PasswordHasher`, `Session` and `Validator` in Controller, and `SecureUI` in View. Then sweep over the modified files. | The project tree. | "We added six classes. Each security concern lives in one place: authentication, authorization, validation and hashing. Then we changed the database layer, the main class and every screen to use them. Only Product and Home are unchanged." | — |
| 1.2 | Open `PasswordHasher.java`. Show line 17 (`ITERATIONS = 600000`), line 27 (`hash`) and line 49 (`MessageDigest.isEqual`). | The code. | "Passwords are hashed with PBKDF2-HMAC-SHA256, 600,000 iterations and a random 16-byte salt per user, and compared in constant time." | 2.1.3 |
| 1.3 | Open `Auth.java`. Show line 12 (the generic message), line 51 (`dummyVerify` for unknown users) and line 64 (`recordFailedLogin`). Then in `SQLite.java` show line 25 (`LOCKOUT_THRESHOLD = 5`). | The code. | "Every failure returns the same message. Unknown usernames still spend the hashing time, so timing gives nothing away. The fifth failure in a row sets the role to 1. Any error inside login returns 'denied'." | 2.1.2, 2.1.4, 2.1.8 |
| 1.4 | Switch to the app. Log in as `admin` / `WrongPass@1`, then as `ghost` / `Whatever@1`. | Only Login and Register are reachable. "Invalid username and/or password." both times. Passwords show as dots. | "A wrong password and a user who doesn't exist look identical. Password fields are masked. In the form files we changed them from text fields to password fields." | 2.1.1, 2.1.4, 2.1.7 |
| 1.5 | Click REGISTER, username `demo1`. Try `Ab1!` in both fields, then `Password1` in both. Then `Demo@1234` in both. | The policy message twice, then "Registration successful." | "Ab1! is too short: passwords are 8 to 64 characters. Password1 has no symbol. Each rule is checked separately. New accounts are always role 2." | 2.1.5, 2.1.6 |
| 1.6 | Log in as `client2` / `Wrong@0000` five times, then as `client2` / `Client2@1234`. | The generic message every time, even with the correct password. | "Five failures in a row lock the account as role 1. Even the correct password is refused now." | 2.1.8 |
| 1.7 | Log in as `client1` / `Wrong@0000` once, then as `client1` / `Client1@1234`. Click OK, then LOGOUT. | Client Home, with "Last login attempt: …", "Status: FAILED", "Failed attempts since your last successful login: 1". | "Each login reports when the account was last used and whether that attempt failed." | 2.1.9 |
| 1.8 | In the terminal in `dist`, run the command below this table. | Every password starts with `PBKDF2$600000$`. | "The database stores only salted hashes." | 2.1.3 |

Command for step 1.8:

- Windows: `..\sqlite3.exe database.db "SELECT username, password FROM users;"`
- Mac: `sqlite3 database.db "SELECT username, password FROM users;"`

**Hand-off:** "Presenter 2 covers who can do what, and how input is checked."

---

## Presenter 2 – Authorization and Data Validation (about 4½ minutes)

| # | Do this | The app or screen shows | Say | Item |
|---|---|---|---|---|
| 2.1 | Open `AccessControl.java`. Show line 20 (the `Permission` list), line 72 (`authorize`) and line 98 (`logViolation`). Then `AdminHome.java` line 60 (`applyPermissions`). | The code. | "This is our single site-wide authorization component. One list maps every feature to its roles. Every button calls authorize() first, and a refusal is logged. No session, an unknown role or any error means deny. The Home panels only show tabs that the role is allowed to use." | 2.2.1, 2.2.2, 2.2.3, 2.5.4 |
| 2.2 | Open `Validator.java`. Show lines 12–14 (length limits), line 20 (the username whitelist) and line 65 (`isValidRole` 1–5). Then in `SQLite.java` show line 387 (a `PreparedStatement` with `?`). | The code. | "Validation only accepts or rejects. Nothing is cleaned. It uses whitelist regular expressions, number ranges such as role 1 to 5, and a maximum length for every field. Every query is a PreparedStatement, so input never becomes SQL." | 2.3.1, 2.3.2, 2.3.3, 2.3.4 |
| 2.3 | Switch to the app. Log in as `client1` / `Client1@1234`, click OK, then PRODUCTS. Select Antivirus, PURCHASE `0`. Then click "Admin Home" in the sidebar. LOGOUT. | Client Home with only the PRODUCTS and HISTORY tabs and only the PURCHASE button. "Quantity must be a whole number from 1 to 9999." Then "Access denied. You do not have permission to open this page." | "Clients land on their own Home page and can only buy. Out-of-range numbers are rejected. Opening another role's panel is refused and logged." | 2.2.2, 2.2.4, 2.3.2, 2.2.3 |
| 2.4 | Log in as `staff` / `Staff@1234`, click OK, then PRODUCTS. ADD with name `<script>`, stock `5`, price `10`. LOGOUT. | Only the PRODUCTS tab, with ADD, EDIT and DELETE. "Product name must be 1-50 letters/digits, single spaces between words." | "Staff only manage products. Suspicious input is rejected completely, not cleaned." | 2.2.2, 2.3.1 |
| 2.5 | Log in as `manager` / `Manager@1234`, click OK, then HISTORY. LOGOUT. | The PRODUCTS and HISTORY tabs, with every user's purchases. | "Managers manage products and see all purchase history. There's no Users or Logs tab." | 2.2.2 |
| 2.6 | On Login, enter username `admin' OR '1'='1` with any password. | The generic login message. | "SQL injection fails: validation rejects the input, and the query is parameterized anyway." | 2.3.4 |
| 2.7 | Log in as `admin` / `Admin@1234`, click OK, then USERS. | Only the USERS and LOGS tabs. The list shows admin 5, manager 4, staff 3, client1 2, client2 1, demo1 2, with no passwords. | "Here are our accounts, one per role. client2 is role 1 from the lockout. The admin only manages users and logs: least privilege." | 1.1.1, 1.1.2, 1.1.3, 2.2.2 |
| 2.8 | Select `client2`, LOCK/UNLOCK, Yes. At CONFIRM IDENTITY type `Wrong@0000`. Then repeat with `Admin@1234`. Stay logged in. | "Incorrect password. The action was cancelled." Then "User unlocked." `client2` is back to role 2. | "Critical actions, including password and role changes, ask for the admin's password again first." | 2.1.10 |

**Hand-off:** "Presenter 3 covers error handling and the audit log."

---

## Presenter 3 – Error Handling, Logging and Fail-Secure (about 3½ minutes)

| # | Do this | The app or screen shows | Say | Item |
|---|---|---|---|---|
| 3.1 | Open `Main.java` line 63 (`installFailsafe`). Then in `SQLite.java` show any `catch (Exception ex)` block. Then `MgmtLogs.java` line 32 (`debugBtn.setVisible(false)`). | The code. | "Every database method catches its errors and returns a safe value, so nothing crashes and nothing technical is shown. Anything unexpected goes to this global handler: it logs ERROR, ends the session, shows a generic message and returns the user to the unprivileged Login page. The debug mode is removed." | 2.4.1, 2.4.2, 2.4.3, 2.4.4 |
| 3.2 | Show `build.xml` line 76 (the `-post-jar` target). | The code. | "When NetBeans builds the project, this copies the database into dist, so the distribution always runs on its own." | — |
| 3.3 | Switch to the app (still logged in as admin). Click LOGS. Point at `AUTH_SUCCESS`, `AUTH_FAIL`, `VALIDATION_FAIL`, `ACCESS_DENIED` and `REAUTH_FAIL`. Scroll to client2's five "wrong password" entries, with `LOCKOUT` directly above the fifth. | Timestamped entries, newest first. No debug button. | "Every login, every rejected input and every access violation is logged with a timestamp. Here, client2 locks at exactly the fifth failure. Only the admin has this Logs tab." | 2.5.1, 2.5.2, 2.5.3, 2.5.4, 2.1.8 |
| 3.4 | Click CLEAR, Yes, re-authenticate with `Admin@1234`. LOGOUT. | Only "Security logs cleared" by admin remains. | "Clearing logs is admin-only, needs re-authentication, and is itself logged." | 2.5.1 |
| 3.5 | Close the app. In `dist`, rename `database.db` to `database.bak`. Start the app and log in as `admin` / `Admin@1234`. | "Invalid username and/or password." No crash or error details. | "If the system can't verify a user, even one with the correct password, it denies access and shows only a friendly message. It fails closed." | 2.1.2, 2.2.3, 2.4.2 |

**Closing:** "That covers the whole checklist: authentication, authorization, validation, error handling and logging. Thank you."

---

## After recording

1. Close the app.
2. In `dist`, delete `database.db` and `database.bak`. Then copy `database.clean.db` and rename the copy to `database.db`.
