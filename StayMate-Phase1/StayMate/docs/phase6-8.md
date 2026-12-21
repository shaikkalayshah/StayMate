# StayMate | Phases 6, 7 and 8

Use this update with a working Phase 5 StayMate project. It contains changed source files, the SQL upgrade, a read-only check, a file list and a compiled WAR. Keep your existing Eclipse project, pom.xml, database and local accounts. No new Maven dependencies are required.

## One installation for all three phases

1. In Eclipse open **Servers**, right-click **Tomcat v10.1 Server** and select **Stop**. Back up your project. In MySQL Workbench use **Server → Data Export**, choose staymate_db, export structure and data to a self-contained file and keep that backup private.
2. Extract StayMate-Phases-6-8.zip outside the workspace. In Eclipse use **StayMate → Properties → Resource → Location** to find your existing folder containing pom.xml. The previous location was C:\STAYMATE2\StayMate-Phase1\StayMate.
3. Compare any personal edits against **docs/changed-6-8.txt**. Merge **src**, **database** and **docs** from the ZIP into that folder. Replace the matching files after saving personal edits. Leave all unrelated files in place. Do not import another project or copy build into Eclipse.
4. In Workbench use the local administrator connection for the existing database. Open **database/phase6-8.sql** using **Ctrl+Shift+O**, then run the whole script using **Ctrl+Shift+Enter**. Expect green checks and 33 base tables on the standard installation. Only this upgrade script is needed. Do not rerun schema.sql, sample-data.sql or any previous phase scripts.
5. Select StayMate in Eclipse and press **F5**, then **Alt+F5 → StayMate → OK** to update Maven. Use **Run As → Maven build…**, enter **clean verify** in Goals and click **Run**. Expect BUILD SUCCESS and 34 tests with zero failures on the unmodified Phase 5 baseline plus this patch.
6. Keep Tomcat 10.1 in **Project → Properties → Targeted Runtimes**. Leave STAYMATE_DB_PASSWORD, STAYMATE_DB_PORT and STAYMATE_MAIL_MODE unchanged in **Servers → double-click Tomcat → Open launch configuration → Environment**. Keep local mail on a private development computer only.
7. In Servers, right-click Tomcat, select **Publish**, then **Start**. Open http://localhost:8081/StayMate/login and refresh with **Ctrl+F5**. Use separate normal and private browser windows to test different roles.
8. Optionally run **database/verify-6-8.sql** in Workbench. The checks should show 4 additions and zero inconsistencies. The last two queries default to property 4. Empty results are possible for an unused property. The rent at checkout is a snapshot. The invoice balance reflects subsequent verified payments.

The optional build/StayMate.war is for a separate standalone Tomcat 10.1 with the same database upgrade and environment. Run a single deployment. The WAR includes the baseline project and these changes, so personal edits made on the laptop require a local build.

## First check with your existing property

Sign in as its owner and select **GVK Men's PG & Hostel**. Open **Rent & invoices** and search for the resident, then open **Deposits**. Neither screen requires an active bed to display past transactions. Viewing them does not submit or verify a payment.

For an ₹8,000 monthly rate in December, 19–31 December inclusive gives ₹8,000 × 13 ÷ 31 = ₹3,354.84. A checkout completed on 19 December for a stay starting that day gives ₹8,000 × 1 ÷ 31 = ₹258.06 before other charges. A ₹2,000 deposit with no deductions or recorded refunds leaves ₹2,000 to refund separately. Your actual amounts depend on the saved settlement. This upgrade preserves existing invoices and settlements.

A former resident keeps access to payment history, statements, deposits, notifications and profile settings. **Daily life** appears during an active stay. For those tests use a separate demo resident with an active allocation. If the original sample data is still present, asha6@example.invalid at Amber Courtyard (Demo) is one example. Use an account you control on your isolated test database. For a local recovery code, use the existing Forgot password screen and the private `%USERPROFILE%\.staymate\outbox` folder belonging to the Tomcat user. Keep credentials and codes private.

## Phase 6 | Rent, payments and expenses

**Purpose** — Keep monthly charges, payment receipts, deposits and expenses distinct. Amounts use decimal rupees. Operations are scoped to the selected property or signed-in resident.

- **Rent & invoices** lets the owner generate missing invoices for the current or an earlier month. Repeating a month skips existing invoices, including cancellations. A transfer retains the original invoice for that month. A mid-month admission or departure is prorated by actual calendar days, including the departure day. The run reviews overdue balances across billing months. Review **Fees & visiting hours** first. With fees enabled a fixed fee applies after the grace period to an overdue balance with no paid amount, pending payment or existing fee.
- **Optional automatic billing** starts only if you add STAYMATE_AUTO_RENT=true to the Tomcat launch environment and restart. It checks every active property shortly after startup and then hourly while Tomcat is running. It fills the current month and checks overdue balances. It is off by default. Use manual generation for missing older months. Checkout fills a missing current-month invoice for the departing resident only.
- The owner can set utility, meal and other charges, apply a discount and cancel an eligible invoice with a reason. Pending payments and prior receipts lock manual edits. Open invoice details to review changes. A posted receipt updates the balance only once.
- Residents submit the amount, date, method and reference after payment. An image is optional. Staff verify independently, then use **Payments & receipts** to verify or reject with a reason. Staff can also record money received directly. Verified payments produce numbered receipts. Use **Print receipt / Save as PDF** and the browser's PDF destination. An owner can reverse an incorrect verified entry with a reason.
- **Deposits** follows the full transfer history. An owner can record top-ups and completed refunds in parts. A checkout can record an approved deduction and funds already returned. The remaining refund stays visible. Rent credit from an early checkout is separate from the security deposit. Handle any actual credit repayment outside the application.
- **Expenses & reports** is owner-only. The monthly result is verified collections by payment date minus expenses by expense date. Deposits are excluded. Use rent and expense CSV exports for reconciliation. The category filter narrows expense rows while totals remain property-wide for the selected month.

StayMate records transactions. It does not contact a payment gateway, move money or independently confirm a bank transaction. Only use fictional transactions in an isolated test database.

## Phase 7 | Maintenance and resident services

**Purpose** — Give active residents and authorized staff a shared history of service requests and communications.

- **Complaints** supports a category, priority, description, optional image, assignment, staff notes, resident replies, resolution, reopening within seven days of resolution and rating.
- **Food menu** supports weekly drafts and publication. An eligible resident can leave one rating for a served meal. A rated meal cannot be overwritten.
- **Leave requests** records dates, reason and return details. Staff review decisions and record completion. Overlapping approved leave is blocked.
- **Visitors** allows resident requests and staff registration. Use the configured visiting hours in India time. Approve, check in and check out in order.
- **Announcements** supports priority, expiry and archiving. Active residents see published, unexpired notices for their own property.

## Phase 8 | Resident dashboard and notifications

**Purpose** — Give each resident one place to see a current stay, review prior stays and charges, and manage personal details.

- **Dashboard** shows accommodation, balances and updates. **My accommodation** includes requests, stay history, house rules and checkout. A completed checkout releases the bed. Pending payment submissions must be reviewed first. When already-paid rent exceeds prorated charges, the difference is recorded as a settlement credit.
- **Notifications** supports individual and bulk read actions. Rent and expiring reservation reminders are checked on dashboard access and deduplicated. Alerts appear inside StayMate. No external delivery service is required.
- **Profile & settings** contains contact details, an optional private photo, profile and emergency information, optional weekly menu and property news alerts, and password change. Changing the password requires the current password and signs out the current session.
- On narrow screens open **Menu** above the dashboard to switch sections.

## Test checklist

Use separate test records. A screen that shows a resident as checked out should still let that resident read past statements and submit a payment against their own unpaid invoice.

| Phase | Try on the test database | Expected result |
|---|---|---|
| 6 | Generate the same month twice as an owner | No second invoice for the same property, resident and month. A fixed late fee is charged at most once. |
| 6 | Submit ₹100 against an unpaid ₹258.06 invoice | ₹258.06 before verification, ₹158.06 after verification. A repeated verification is refused. |
| 6 | Record the remaining ₹158.06 and print a receipt | ₹0.00 left. Only the selected receipt appears in print preview. |
| 6 | Try to submit more than the remaining balance, including pending payments | Request refused. No new receipt. |
| 6 | Record a demo expense and export CSV | The selected month reflects the expense. An assigned manager cannot access the owner's expense report. |
| 6 | Record two ₹1,000 refunds on a ₹2,000 deposit in the demo database | The amount pending falls to ₹1,000 and then ₹0. Over-refunding is blocked. |
| 7 | Open a complaint, assign it, resolve, reopen, resolve again and rate | History retains both resolutions. Rating closes the complaint. |
| 7 | Save a menu draft, publish the week and rate a meal after serving starts | The draft remains private until publication. A duplicate rating is refused. |
| 7 | Approve a leave request, then try to approve an overlapping request | The conflicting approval is rejected. |
| 7 | Approve a visitor and record arrival and departure during visiting hours | The visit shows both timestamps. |
| 8 | Publish a notice, open Notifications as a resident and mark it read | The unread count decreases. |
| 8 | Update contact information and change password | The new details persist. Password change signs the user out. |
| 8 | Check out after a transfer, with a pending payment submission | Resolve that submission before settlement. The deposit follows the transfer. |
| 8 | View the dashboard after checkout | Active-stay actions disappear. Past invoices, payment history and refund records remain visible. |

## Source map for Eclipse

Open **Java Resources → src/main/java**. All packages below start with **com.staymate**. See **docs/changed-6-8.txt** for the exact paths.

| Package and file | Behavior |
|---|---|
| servlet/WorkspaceServlet.java | Routes the existing dashboard URLs, serves authorized files, wraps writes in commit or rollback and redirects after success. |
| service/Operations.java | Checks property assignment or resident identity, records unique submissions and audit entries, dispatches service methods and processes personal settings. |
| service/BillingService.java | Generates missing rent, reviews pending payments, issues numbered receipts, tracks deposits and saves expenses. |
| service/MonthlyBilling.java and listener/DatabaseListener.java | Start and stop the optional billing worker with the web application. |
| service/AccommodationService.java and service/PropertyService.java | Reconcile deposits across transfers, prorate at checkout and prevent archival with unsettled balances. |
| service/CommunityService.java | Checks ticket transitions, weekly menu and feedback rules, leave conflicts, visiting hours and notice publication. |
| dao/DeskDao.java | Reads scoped records with JDBC, calculates summaries and builds the in-app reminders. |
| util/Report.java | Escapes CSV fields and shows zero collectible balance for cancelled invoices. |
| src/test/java/com/staymate/OperationsTest.java | Runs the new billing, calendar, leave and CSV checks alongside the Phase 5 tests. |

The view files live in **src/main/webapp/WEB-INF/views/stays**. The staff and resident shells include extras.jspf for navigation and section.jspf to select the JSP from the desk subfolder. Shared controls live under **WEB-INF/tags**. The existing assets/css/stays.css and assets/js/stays.js handle layout, mobile navigation, confirmation and single-document printing.

The four additional MySQL tables are **service_files** for private, re-encoded images, **resident_preferences** for optional alerts, **operation_keys** for repeated submissions and **billing_events** for invoice changes. Existing rent and resident data remain in the original tables. The script extends permissions for staymate_check@localhost. Database privileges are separate from the role checks in the application.

## Troubleshooting and rollback

- **Missing tables or permission errors** — Verify that Workbench and Tomcat point to the same MySQL port and schema. Run the complete phase6-8.sql with the local administrator. It is safe to repeat on the standard Phase 5 schema. Check the Eclipse console for an SQL state and code. Keep password values out of screenshots.
- **Old sidebar** — Check the Resource Location, refresh the project, publish the correct module, restart Tomcat, then refresh with Ctrl+F5. An owner must first select a property. A former resident has no active-stay forms.
- **JSP errors** — Keep Tomcat 10.1 selected and refresh Maven. Use the working Phase 5 pom.xml with its provided JSP API. Use Java 17 or newer.
- **Upload refused** — Choose a real JPG, PNG or WebP file up to 5 MB and 16 megapixels. The application stores a resized JPEG. No property photo is required.
- **Already submitted or record changed** — Reload the related list and check the latest status before retrying. Avoid resubmitting an old tab.
- **Rollback** — Stop Tomcat and restore your backed-up source. The additional tables can stay in place. If users have posted new payments or settlements, reconcile their records before restoring any database backup, which would discard newer changes. Preserve the updated database and consult the transaction history.

## Tested environment

Maven 3.9.9 on JDK 21 targeting Java 17, Apache Tomcat 10.1.26, MySQL 8.0.46 and Chromium in an isolated Linux environment. The database migration was reapplied to verify the table count. End-to-end checks used separate owner, manager and resident sessions, simulated payment records and a private test database. Browser layout checks covered 375, 768 and 1366 pixel widths. The user's Windows/Eclipse installation, real bank transfers, external email and public deployment were outside these tests.
