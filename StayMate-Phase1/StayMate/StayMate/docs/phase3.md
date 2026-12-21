# StayMate • Phase 3 | Accounts and permissions

This checkpoint enables registration, login, role-specific account pages, logout and password recovery. A dashboard shows only the user's contact details and active properties or current accommodation. Full operations and analytics come in later phases.

## Apply to your existing Eclipse project

1. Stop Tomcat in Eclipse. Back up the project or commit any personal edits. Extract the ZIP outside your workspace. Copy the contents of the extracted StayMate folder into C:\STAYMATE2\StayMate-Phase1\StayMate. Merge the folders. Review the accompanying file list before replacing customized files. Do not import a second project or copy the WAR into Eclipse.
2. In Workbench, connect as your local administrator. Open database\phase3-access.sql with Ctrl+Shift+O and run the whole file with Ctrl+Shift+Enter. Check the final grants for staymate_check@localhost. Keep the existing password, schema and sample data. No new database tables are required. Do not rerun the previous SQL scripts.
3. In Eclipse press F5 on StayMate, then Alt+F5 → select StayMate → Update project configuration from pom.xml → OK. The listener now uses Connector/J at compile time. Wait for Maven to finish. Enable Project → Build Automatically. Right-click StayMate → Run As → Maven build… → Goals → verify → Run. Expect ten unit tests and BUILD SUCCESS. Refresh the project afterwards.
4. Double-click Tomcat in Servers → Open launch configuration → Environment. Preserve STAYMATE_DB_PASSWORD and STAYMATE_DB_PORT. Add STAYMATE_MAIL_MODE with value local for private development only. Keep Append environment selected. Apply → OK. Do not share this screen.
5. Check Servers → Tomcat → Add and Remove… and confirm StayMate is configured. Publish and start Tomcat. Visit http://localhost:8081/StayMate/ for login or http://localhost:8081/StayMate/register for registration. The previous environment check is at /StayMate/hello on localhost. The prebuilt WAR under build is for a separate standalone Tomcat if needed, with the same environment and grants. Use one deployment at a time.

## Try the flows

- Register a new resident with a fictional name, unique email, an Indian mobile number, matching 8–128 character passwords and acceptance of terms. Expect the login page with a success message. Log in and check the resident dashboard has no active allocation. Log out, then try returning directly to /StayMate/resident/dashboard. Login should be required.
- Register a property owner with a different email. Log in, then try /StayMate/manager/dashboard. Expect 403. A fresh owner has no properties yet. The browser cannot select the manager role at registration.
- To use the seeded accounts on your private local installation, open Forgot password and request a code for meera1@example.invalid (owner), kavita3@example.invalid (manager) or asha6@example.invalid (resident). These records come from Phase 2. Use a different password for each. This is separate from the Tomcat database password.
- In File Explorer enter %USERPROFILE%\.staymate\outbox. Sort by Date modified and open the newest reset file addressed to the test account. Paste only the code and re-enter the email at /StayMate/reset-password. Codes expire after 15 minutes and a newer code supersedes an older one. Delete the local messages after testing. Files are private to the Windows profile only if its filesystem permissions are private.
- Confirm that reuse fails, the old password fails and the new one works. Test another browser session to check password changes invalidate prior access on the next protected request.
- Sign in as the seeded manager. Select the assigned property, then try /StayMate/manager/dashboard?propertyId=3. With the original seed assignments this should return 403. An owner cannot read a different owner's property. Revoking a manager assignment removes that property on the next protected request.
- A POST missing the current session's csrf field returns 403. Logout is POST only. Wait over 30 minutes without requests to test idle expiry. Failed requests above the per-email limit return 429. The window is ten minutes with six attempts per action and address, three for recovery requests and 30 per action and source IP. Successful posts also count. Limits are local to the Tomcat instance.

## Delivery modes

Missing configuration disables code delivery. Local mode writes test messages outside the web application. Use it only with a private local database and private workstation. No external email is sent. For a separate staging installation use STAYMATE_MAIL_MODE=smtp and define STAYMATE_SMTP_HOST, STAYMATE_SMTP_USER, STAYMATE_SMTP_PASSWORD and STAYMATE_SMTP_FROM. The provider must accept authenticated STARTTLS on port 587. Verify the sender, test delivery and protect credentials before external use. A generic response does not guarantee delivery. Never publish this demonstration database or enable local recovery on a public host. Production also requires HTTPS, secure cookies, reviewed database privileges and environment-specific TLS trust.

## Code map

Paths below are relative to src/main/java/com/staymate unless stated otherwise.

| File | Responsibility |
|---|---|
| model/User.java | Account fields and canonical dashboard route |
| dao/UserDao.java | Prepared account queries and role-scoped property selection |
| dao/ResetDao.java | Store token digests and consume them conditionally |
| service/AuthenticationService.java | Validation, registration, password verification and transactional reset |
| service/ResetDelivery.java | Local outbox or SMTP delivery |
| servlet/auth/AuthServlet.java | Form handling, session rotation, redirects and rendering |
| filter/SecurityFilter.java | Recheck active account, password stamp, role, property access, CSRF and response headers |
| util/PasswordUtil.java | Salted PBKDF2-HMAC-SHA256, 600,000 iterations, random codes and SHA-256 token digests |
| util/AttemptLimiter.java | Bounded per-instance request counters |
| listener/DatabaseListener.java | Connection pool and driver shutdown |
| src/main/webapp/WEB-INF/views/auth | Escaped JSP views for forms, dashboard and errors |
| src/main/webapp/assets | Shared styles and password visibility controls |
| src/test/java/com/staymate/AuthenticationTest.java | Password, validation, role and throttling tests |

## Troubleshooting

- 503 with MySQL 1142 or 1143 in the Console means missing grants. Run phase3-access.sql under an administrator account on the same MySQL server. Code 1045 means check the existing credentials.
- If /hello works but registration returns 404, check the merge path, Maven dependencies and server module. Run Project → Clean for StayMate, wait for the automatic build, then republish.
- If the login page shows an expired form message, enable cookies and use localhost consistently. Open a fresh tab after logging in or out in another tab.
- If no local message appears, check the spelling of the email and STAYMATE_MAIL_MODE, restart Tomcat and check the Windows profile running Tomcat. Check Console for delivery errors without sharing secrets.
- The earlier Phase 1 smoke test expects a greeting at the root. The root now redirects to login. Use /hello to test the connection.
