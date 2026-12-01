# SECURITY Svcs – Live Demo Script (3 Presenters)

About 20 minutes in total. Each presenter covers one part of the checklist and drives the app during their part:

- **Presenter 1 (about 6 minutes):** pre-demo accounts (1.1) and Authentication (2.1).
- **Presenter 2 (about 7 minutes):** Authorization (2.2) and Data Validation (2.3).
- **Presenter 3 (about 6 minutes):** Error Handling (2.4), Logging (2.5) and the fail-secure test (2.1.2).

The steps follow the Test Cases table (Table 6) in `Security_Documentation`, in the same order. Each step changes the database for the next one, so run them in order on a fresh copy of the distribution.

---

## Before the demo (whole team, 10 minutes)

1. Unzip the submission on the demo machine and use the `dist/` folder inside `CSSECDV MP`. Keep it there, because the Windows command in step 1.12 uses `sqlite3.exe` from the project folder. `dist/` must contain `CSSECDV.jar`, `lib/sqlite-jdbc-3.41.2.2.jar` and `database.db`.
2. In `dist/`, make a backup of the database: copy `database.db` to `database.clean.db`. You restore it after the demo, or between rehearsals.
3. Check Java: `java -version` must show Java 8 or newer.
4. Open a terminal (Command Prompt on Windows) in `dist/`. Presenter 1 uses it for step 1.12 and Presenter 3 for step 3.5.
5. Have these files open in NetBeans or an editor for the code walk-throughs: `src/Controller/AccessControl.java`, `Validator.java`, `SQLite.java` and `Main.java`.
6. Start the app from `dist/`: double-click `CSSECDV.jar`, or run `java -jar CSSECDV.jar`. Starting it from `dist/` matters, because the app opens the `database.db` in the folder it is started from.

**Demo accounts (checklist 1.1):**

| Username | Password | Role | Lands on |
|---|---|---|---|
| `admin` | `Admin@1234` | 5 – Administrator | Admin Home |
| `manager` | `Manager@1234` | 4 – Manager | Manager Home |
| `staff` | `Staff@1234` | 3 – Staff | Staff Home |
| `client1` | `Client1@1234` | 2 – Client | Client Home |
| `client2` | `Client2@1234` | 2 – Client | Client Home |

**Text to copy and paste during the demo:**

| Used in step | Value |
|---|---|
| 1.6 (password too long, 70 characters) | `Aa1!xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx` |
| 1.7 (username too long, 21 characters) | `abcdefghijklmnopqrstu` |
| 2.9 (product name too long, 51 characters) | `AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA` |
| 2.13 and 2.16 (SQL injection) | `' OR 1=1 --` and `admin' OR '1'='1` |

---

## Presenter 1 – Accounts and Authentication (1.1, 2.1)

**Opening line:** "We secured the SECURITY Svcs app against every item on the checklist. For the demo we prepared one account per role: `admin` (role 5), `manager` (4), `staff` (3) and the clients `client1` and `client2` (2). Presenter 2 will show them all in the admin's Users list. I'll start with authentication: who can get in, and how we protect credentials."

| # | Do this | The app shows | Say | Item |
|---|---|---|---|---|
| 1.1 | Point at the first screen. | The Login page with only LOGIN and REGISTER. | "Nothing is reachable without logging in. Only Login and Register are public." | 2.1.1 |
| 1.2 | Click LOGIN with both fields empty. | "Invalid username and/or password." | "Every failure gives the same generic message." | 2.1.4 |
| 1.3 | Log in as `admin` / `WrongPass@1`, then as `ghost` / `Whatever@1`. | The same generic message both times. | "A wrong password and a user that doesn't exist look identical, so attackers can't find valid usernames. We even spend the same hashing time on unknown users." | 2.1.4 |
| 1.4 | Type into the password field. | Dots instead of characters. | "Every password field in the app is masked, including the re-authentication prompt you'll see later." | 2.1.7 |
| 1.5 | Click REGISTER. Enter `demo1`, password `password` in both fields, click REGISTER. Then try `Password1` (has upper, lower and digit, but no symbol) in both fields. | The password policy message both times. | "Registration requires uppercase, lowercase, a digit and a symbol. Each rule is checked separately: `Password1` meets three of them and is still rejected because it has no symbol." | 2.1.5 |
| 1.6 | Try `Ab1!` in both fields, then paste the 70-character password into both. | The policy message both times. | "Passwords must be 8 to 64 characters." | 2.1.6 |
| 1.7 | Paste the 21-character username, with `Demo@1234` in both password fields. | "Username must be 3-20 letters or digits only." | "Every field has a maximum length, and usernames are letters and digits only." | 2.3.3 |
| 1.8 | Username `demo1`, PASSWORD `Demo@1234`, CONFIRM `Demo@9999`. | "Passwords do not match." | | 2.1.5 |
| 1.9 | Username `demo1`, `Demo@1234` in both fields. | "Registration successful. You may now log in." Back on Login. | "New accounts always get role 2, Client." | 2.1.5 |
| 1.10 | Log in as `client2` / `Wrong@0000` five times. Then log in as `client2` / `Client2@1234`. | The generic message six times. The correct password is refused too. | "After exactly five failures in a row the account is set to role 1, Disabled. Even the right password no longer works until an admin re-enables it. Presenter 2 will show client2 as role 1 and unlock it, and Presenter 3 will show the log entry written on the fifth failure." | 2.1.8 |
| 1.11 | Log in as `client1` / `Wrong@0000` once, then as `client1` / `Client1@1234`. | Client Home opens with a dialog: last attempt time, status FAILED, "Failed attempts since your last successful login: 1". Click OK, then LOGOUT. | "On every login we report when the account was last used and whether that attempt failed, so users notice if someone else tried their account." | 2.1.9 |
| 1.12 | In the terminal in `dist/`, run the command below this table. | Every password is `PBKDF2$600000$<salt>$<hash>`. | "Passwords are never stored in plain text: PBKDF2-HMAC-SHA256 with 600,000 iterations and a random 16-byte salt per user." | 2.1.3 |

Command for step 1.12:

- Windows: `..\sqlite3.exe database.db "SELECT username, password FROM users;"` (uses `sqlite3.exe` from the `CSSECDV MP` project folder)
- Mac: `sqlite3 database.db "SELECT username, password FROM users;"` (macOS includes `sqlite3`. Don't use the project's own `sqlite3` file: it's an old Intel build that macOS refuses to run.)

**Hand-off:** "Re-authentication (2.1.10) is part of the admin actions, so Presenter 2 will show it. Presenter 3 closes with a test that the login fails securely (2.1.2)."

---

## Presenter 2 – Authorization and Data Validation (2.2, 2.3)

**Opening line:** "Each role only sees and does what its description allows. Every action is checked again in code by one component, AccessControl, not just hidden in the UI."

| # | Do this | The app shows | Say | Item |
|---|---|---|---|---|
| 2.1 | Log in as `client1` / `Client1@1234`. Click OK on the dialog. | Client Home with only the PRODUCTS and HISTORY tabs. | "Each role lands on its own Home page." | 2.2.4, 2.2.2 |
| 2.2 | Click PRODUCTS. | Only the PURCHASE button. No ADD, EDIT or DELETE. | "Clients can only purchase." | 2.2.2 |
| 2.3 | Select Antivirus, click PURCHASE, enter `0`. Repeat with `99999`. | "Quantity must be a whole number from 1 to 9999." both times. | "Numbers are checked against fixed ranges." | 2.3.2 |
| 2.4 | Select Antivirus, PURCHASE, enter `1`. | "Purchase successful." Antivirus stock drops by 1. | | 2.2.2 |
| 2.5 | Click HISTORY. | Only `client1`'s purchases. | "Clients only see their own purchase history." | 2.2.2 |
| 2.6 | Click "Admin Home", "Manager Home" and "Staff Home" in the sidebar. | "Access denied. You do not have permission to open this page." each time. Still on Client Home. | "Clicking another role's panel is refused, and each attempt is logged. Presenter 3 will show those log entries." Then LOGOUT. | 2.2.3, 2.5.4 |
| 2.7 | Log in as `staff` / `Staff@1234`. Click PRODUCTS. | Only the PRODUCTS tab, with ADD, EDIT and DELETE, and no PURCHASE. | "Staff manage products and nothing else." | 2.2.2 |
| 2.8 | ADD with name `<script>`, stock `5`, price `10`. | "Product name must be 1-50 letters/digits, single spaces between words." | "Bad input is rejected completely. We never strip or clean it." | 2.3.1 |
| 2.9 | ADD with name `Widget`, stock `-5`, price `10`. Then name `Widget`, stock `5`, price `abc`. Then the 51-character name with stock `5`, price `10`. | The stock range message, the price message, then the name message. | "Type, range and maximum length are all checked." | 2.3.2, 2.3.3 |
| 2.10 | ADD `Demo Item`, stock `5`, price `9.99`. Select it, EDIT stock to `7`. Select it, DELETE, confirm Yes. | "Product added.", "Product updated.", "Product deleted." | | 2.2.2 |
| 2.11 | Click "Manager Home". | "Access denied…" | Then LOGOUT. | 2.2.3 |
| 2.12 | Log in as `manager` / `Manager@1234`. Click HISTORY. | PRODUCTS and HISTORY tabs. History lists every user's purchases. | "Managers manage products and can see all purchase history." | 2.2.2 |
| 2.13 | Click SEARCH USERNAME OR PRODUCT and enter `' OR 1=1 --`. | "Search must be 1-50 letters/digits, single spaces between words." | | 2.3.4, 2.3.1 |
| 2.14 | SEARCH again with `client1`. | Only `client1`'s rows. | | 2.2.2 |
| 2.15 | Click "Admin Home". | "Access denied…" | Then LOGOUT. | 2.2.3 |
| 2.16 | On Login, enter username `admin' OR '1'='1` with any password. | The generic login message. | "SQL injection fails twice over: the input is rejected by validation, and every query is a PreparedStatement anyway." | 2.3.4 |
| 2.17 | Log in as `admin` / `Admin@1234`. | Only the USERS and LOGS tabs. | "The admin manages users and logs only. No products or purchase history, following least privilege." | 2.2.2 |
| 2.18 | Click USERS. | Columns Username, Role, Locked. No passwords. `admin` 5, `manager` 4, `staff` 3, `client1` 2, `client2` 1 (locked by Presenter 1), `demo1` 2. | "Here are our demo accounts, one per role: admin 5, manager 4, staff 3 and clients 2. `client2` is now role 1 because of the five failed logins. Password hashes are never shown." | 1.1.1, 1.1.2, 1.1.3, 2.1.8, 2.2.2 |
| 2.19 | Select `admin`, click LOCK/UNLOCK. | "You cannot perform this action on your own account." | "An admin can't lock, delete or demote themselves." | 2.2.2 |
| 2.20 | Select `client2`, LOCK/UNLOCK, Yes. At CONFIRM IDENTITY, type `Wrong@0000`. | "Incorrect password. The action was cancelled." | "Every critical admin action asks for the admin's password again first." | 2.1.10 |
| 2.21 | Repeat with the correct password `Admin@1234`. | "User unlocked." `client2` is back to role 2. | | 2.2.2 |
| 2.22 | Select `demo1`, CHANGE PASS, enter `Demo@5678` in both fields, OK, re-authenticate with `Admin@1234`. | "Password changed." | "Changing a password requires re-authentication and must meet the same policy." | 2.1.10, 2.1.5 |
| 2.23 | Select `demo1`, EDIT ROLE. Show the drop-down, pick `3-STAFF`, OK, re-authenticate. | Only the choices 1-DISABLED to 5-ADMIN. Then "Role updated." and `demo1` shows 3. | "Roles can only be 1 to 5, and the value is checked again before saving." | 2.3.2 |
| 2.24 | LOGOUT. Log in as `demo1` / `Demo@5678`, then LOGOUT. Log in as `client2` / `Client2@1234`, then LOGOUT. | `demo1` lands on Staff Home. `client2` lands on Client Home again. | "The new role and the unlock both take effect immediately." | 2.2.4 |
| 2.25 | Show `AccessControl.java`. | | "This is the single site-wide component. One permission list maps every feature to its roles, and every button calls `authorize()` before it acts. No session or an unknown role means deny." | 2.2.1, 2.2.3 |
| 2.26 | Show `Validator.java`, then scroll through `SQLite.java`. | | "All validation lives in `Validator.java`: whitelist regular expressions, fixed ranges and maximum lengths. Every check only returns valid or invalid and never changes the input. In `SQLite.java`, every query that takes a value uses a `PreparedStatement` with `?` placeholders. No user input is ever joined into an SQL string." | 2.3.1, 2.3.2, 2.3.3, 2.3.4 |

**Hand-off:** "Presenter 3 will show what happens when things go wrong, and the audit trail of everything we just did."

---

## Presenter 3 – Error Handling, Logging and Fail-Secure (2.4, 2.5, 2.1.2)

**Opening line:** "Errors never reveal how the system works, and every security event leaves a timestamped trail that only the admin can see."

| # | Do this | The app shows | Say | Item |
|---|---|---|---|---|
| 3.1 | Log in as `client1` / `Client1@1234`. PRODUCTS, select Firewall, PURCHASE `50`. | "The purchase could not be completed. Please check the available stock." Stock unchanged. | "Failures show a short, friendly message with no SQL or Java error text. Notice there is also no Logs tab for clients." Then LOGOUT. | 2.4.2, 2.5.1 |
| 3.2 | Log in as `staff`. PRODUCTS, select Scanner, DELETE, Yes. LOGOUT. Log in as `manager`, click HISTORY. | Scanner rows show price and total "N/A". The app keeps running. No Logs tab for staff or manager. | "Missing data is handled instead of crashing." Then LOGOUT. | 2.4.3, 2.5.1 |
| 3.3 | Log in as `admin`. Click LOGS. Point at one entry of each type. Then scroll to Presenter 1's part (near the bottom) and point at the five `AUTH_FAIL` "wrong password" entries for `client2`. Directly above the fifth one (the list is newest first) is `LOCKOUT` "Account disabled after 5 consecutive failed login attempts", and above that the `AUTH_FAIL` "account is disabled" from the correct-password try. | No ENABLE/DISABLE DEBUG MODE button. Entries `AUTH_SUCCESS`, `AUTH_FAIL`, `LOCKOUT`, `VALIDATION_FAIL`, `ACCESS_DENIED`, `REAUTH_FAIL`, `REAUTH_SUCCESS`, `NOTICE`, each with a timestamp, newest first. | "Debug mode is removed, and no screen ever shows a stack trace. Here is the audit trail: successful and failed logins, every rejected input, and every attempt to open another role's panel, for example 'Role 2 attempted to access Admin Home panel'. And here are the five failed logins for client2, with the lockout recorded right at the fifth failure, not before." | 2.1.8, 2.4.1, 2.5.2, 2.5.3, 2.5.4 |
| 3.4 | Click CLEAR, Yes, re-authenticate with `Admin@1234`. | Only "Security logs cleared" by `admin` remains. LOGOUT. | "Only the admin can view or clear logs, clearing needs re-authentication, and it is itself logged." | 2.5.1 |
| 3.5 | Show `Main.installFailsafe()` in `Main.java` and a `catch` block in `SQLite.java`. | | "Every database method catches its errors and returns a safe value instead of crashing. On top of that, `installFailsafe()` is a global handler for any exception nobody caught. It logs an `ERROR` entry, ends the session, shows 'Something went wrong. You have been signed out for your security.' with no technical details, and sends the user back to the unprivileged Login page. A normal user can't make the app crash on purpose, so we show this in the code. We tested it by forcing an exception while logged in." | 2.4.3, 2.4.4 |
| 3.6 | Close the app. In `dist/`, rename `database.db` to `database.bak`. Start the app and log in as `admin` / `Admin@1234`. | The generic "Invalid username and/or password." No crash. | "Even with the right password, if the system can't verify the user it denies access. It fails closed." | 2.1.2, 2.2.3 |
| 3.7 | Close the app. Delete the new empty `database.db` and rename `database.bak` back to `database.db`. | | "That restores the real database." | |

**Closing line:** "That covers all of the checklist: accounts, authentication, authorization, validation, error handling and logging. Questions?"

---

## After the demo or between rehearsals

1. Close the app.
2. In `dist/`, delete `database.db` and copy `database.clean.db` to `database.db`. This brings back the original accounts and products and an almost-empty log.

**If something goes off script:**

- **An account got locked by mistake:** log in as `admin`, USERS, select it, LOCK/UNLOCK, re-authenticate.
- **The admin account itself got locked:** you can't unlock it from the app. Restore `database.clean.db` as above.
- **"Invalid username and/or password" for every account:** the app was probably started from another folder, or `database.db` is missing. Start it from inside `dist/`.
