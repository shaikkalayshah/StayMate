# Phase 9 and 10 · Upgrade and verification

**Phase 9** gives owners a view of rental income, expenses and occupancy across their properties. Managers have a separate shift checklist for assigned properties. **Phase 10** covers regression tests, role restrictions, database checks, packaging and a local Tomcat deployment. Both phases share one update.

## Existing Eclipse and MySQL installation

1. Stop Tomcat in **Servers**. Back up your StayMate project and keep any database backup private.
2. In Eclipse right-click **StayMate → Properties → Resource → Location**. Open that directory in File Explorer. It must contain `pom.xml` and `src`.
3. Extract the update ZIP elsewhere. Compare [the change list](changed-9-10.txt) with your own edits. Copy the extracted `src` directory **beside** `pom.xml` and merge existing folders. Save custom changes before replacing matching files. Do not delete `src`, copy into `src/src` or import a second project.
4. Keep the existing database and Tomcat environment. No upgrade SQL, new libraries or changes to `pom.xml` are needed. You can copy the docs, verification SQL and repository files separately.
5. Select **StayMate → F5**, make sure **Project → Build Automatically** is enabled, and wait for compilation. Right-click Tomcat 10.1 in **Servers → Publish** and then **Start**.
6. Open [the local login page](http://localhost:8081/StayMate/login), use your existing owner login and press **Ctrl+F5**. Select the property, then open **Overview → View reports**. On a small screen expand **Menu** first.
7. Check **Cash flow** for a period with known records. For example, two verified payments of ₹100 and ₹158.06 less one ₹150 expense give ₹108.06 net. The deposit is separate. This example assumes no other transactions in the period. Viewing the report never issues a refund.
8. Optionally run `database/verify-9-10.sql` in MySQL Workbench with access to all tables. The first grid should show 33 base tables for the standard installation. Expect nine zero issue counts in the second grid. Compare the third grid with the default owner totals. Investigate nonzero counts before changing data. This script is read-only.

## Reading the overview and reports

The overview defaults to month-to-date cash totals and six months of trends. **Month to date** expands the date fields. Select both dates and **Apply dates**. Live bed counts and the all-month rent balance remain current. The report date range includes both end dates, spans up to 24 calendar months and follows India time.

| Owner report | What the numbers mean |
| --- | --- |
| Occupancy | Live bed status, room counts and property comparisons. Occupancy is occupied beds divided by total beds. Archived rooms are excluded. No historical snapshot is inferred. |
| Rent collection | Includes non-cancelled invoices for each billing month touched by the range. Paid and outstanding amounts reflect verification to date. The bar chart uses payment dates. |
| Expenses | Uses expense dates. The detail rows belong to the selected property. Separate comparisons cover active properties owned by this account. |
| Cash flow | Verified payments by payment date less operating expenses by expense date. Refundable deposits, refunds and deductions are listed separately. |
| Residents | Stays overlapping the period. A transfer keeps separate bed history without creating another admission. Active and upcoming counts reflect the current state. |
| Complaints | Complaints opened within the period. Includes status and category counts, with time to the latest recorded resolution. |

For a payment received in January against a December invoice, use December in **Rent collection** to check the bill and January in **Cash flow** to see the cash. **Print / PDF** prints the summary and the current detail page. **Export CSV** includes every matching detail record for the selected property, even past the first 20. Save files containing resident details privately.

The manager's **Overview** includes check-ins, active residents, leave requests, visitor activity and urgent complaints. A manager requires an active assignment. **Reports** is owner-only. Residents keep their own invoices, payments, profile and history. No photo upload is required.

## Implementation guide

Paths under `src/main/java/com/staymate` map to the corresponding `com.staymate` packages.

| File | Responsibility |
| --- | --- |
| `servlet/WorkspaceServlet.java` | Routes dashboard requests, checks report access and selects the JSP or CSV response. The owner route is `/owner/dashboard?tab=reports`. |
| `dao/AnalyticsDao.java` | Confirms property scope, reads operational counts, calculates owner cash totals and builds monthly chart series including zero months. |
| `dao/OwnerReports.java` | Chooses a fixed report type. `load` fetches a bounded page and `export` streams the same detail query with property and period columns. |
| `dao/StayDao.java` and `dao/WorkspaceDao.java` | Provide JDBC streaming and workspace data on the request's connection. |
| `service/ReportPeriod.java` | Validates date pairs, converts local event bounds to UTC, and calculates percentages with a zero-denominator guard. |
| `src/main/webapp/WEB-INF/views/stays` | `staff.jsp` includes the overview or reports view. Smaller JSP fragments render occupancy, comparisons, trends and issue counts. |
| `src/main/webapp/assets` | `dashboard.css` and `dashboard.js` supply the responsive design, charts and print controls. Local Inter fonts include their license. The building artwork is an SVG. |
| `src/test/java/com/staymate` | `AnalyticsTest` covers date windows, calculations, permissions and CSV text. `ReportDatabaseIT` checks real queries and access rules on demo data. |

## Release validation

On an isolated Linux installation with JDK 21 targeting Java 17, Maven 3.9.9, Tomcat 10.1.26, MySQL 8.0.46 and Chromium, the following checks passed.

- Maven built the WAR. All 44 unit tests and 6 separately invoked MySQL integration tests passed.
- All six report views, filtered export downloads and PDF output worked. Empty results, paging, property changes, date validation and CSV quoting were exercised.
- The application denied report access to other roles and unrelated properties. Direct access to internal JSPs and submissions missing the required token were rejected.
- A demo allocation went through reservation, check-in, transfer and same-day check-out. Repeating the monthly generation did not duplicate the invoice.
- Partial and full verified payments, overpayment refusal, the three separate invoice lines and a single ₹158.06 receipt PDF were checked. A test expense edit updated cash flow.
- Complaint history, reopening, leave overlap rejection, visitor entry and exit, menu publication, feedback, announcements and notification preferences were exercised.
- The owner, manager and resident views were checked at desktop and narrow widths down to 320 px, including the menu Escape key. The 33-table demo database returned zero issues across all nine read-only checks.

This exercise used fictional local data. It did not issue a real refund, change another installation, publish a repository or deploy to a public host. Windows Eclipse, physical printers, live SMTP and hosted GitHub Actions still require local or target-environment checks. Use [the acceptance checklist](testing-checklist.md) to record additional results.

## Troubleshooting

- **No Reports link** — Sign in as owner and select an active property. If the old design persists, confirm Resource Location, refresh Eclipse, publish and hard-refresh the browser.
- **Publishing failed, missing META-INF files** — Stop Tomcat, refresh the project with F5, then use **Alt+F5 → StayMate → OK** to update Maven. Run **Project → Clean…** for StayMate only. Wait for the build to finish before republishing. Eclipse regenerates `target/m2e-wtp` automatically.
- **Class or JSP error** — Confirm Tomcat 10.1 and JDK 17 or newer. Check that Java, JSP and assets were all merged under one source folder. Look at the first StayMate error in Eclipse Problems.
- **No rows** — Check the chosen property and date range. Test the same dates in Expenses and Cash flow. A transfer changes bed history without moving an earlier invoice.
- **Database error** — Check the MySQL service, port, account grant and environment. Compare the table count with the standard 33. Use your prior upgrade notes if a Phase 8 prerequisite is missing. Avoid reseeding an existing installation.
- **Rollback** — Stop Tomcat, restore your previous source backup, refresh and publish. This update requires no database rollback.
