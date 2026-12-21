# StayMate · Acceptance tests

Use a private disposable instance with fictional accounts and a test-only database. Record results by environment, date, expected outcome and observed outcome. The boxes are for your own installation. The [release notes](phase9-10.md) list checks already performed on the packaged build. Never use real money for a test.

## Repeatable checks

1. In the folder containing `pom.xml`, run `mvn clean verify`. The regular suite has 44 tests. Check `target/surefire-reports` on failure. This command builds the WAR without needing MySQL.
2. For the six optional MySQL tests, prepare a separate local MySQL instance using the README with the supplied sample data and all grants. Use the standard fixture IDs. Point `STAYMATE_TEST_DB_PORT` and `STAYMATE_TEST_DB_PASSWORD` at that isolated instance. Run `mvn -Dtest=ReportDatabaseIT test`. The integration tests use a read-only connection and roll back. The seeded owner needs two properties and a third property belonging to another owner.
3. With the database administrator in Workbench, open `database/verify-9-10.sql`. Expect 33 tables and nine zero issue counts. Compare the current-month grid with the appropriate property under Overview.
4. Start Tomcat. A Windows PowerShell quick check is available via `.\docs\smoke-test.ps1 -BaseUrl http://localhost:8081/StayMate`. Alternatively open the home, listings, login and registration pages. A direct request to `/StayMate/WEB-INF/views/stays/reports.jsp` must be denied.
5. Use three separate browser profiles for the owner, manager and resident. Keep a second unrelated property available to test access boundaries. Use local demo accounts for every change, especially transfers, financial entries and checkout.

## Phase 9 walkthrough

| Action | Expected result |
| --- | --- |
| Owner selects a property, then a different property | Room, bed, resident and financial numbers belong to the selected property |
| Open Occupancy with a mixture of bed states | Occupied, available, reserved and maintenance counts sum to total beds. Empty inventory displays zero without an error |
| Open a new owner's account | An empty state offers property setup |
| Choose a date range with no transactions | Cash and expense totals are zero. Rent uses billing months touched by the range |
| Leave a date blank, swap the dates or exceed 24 calendar months | Validation prevents invalid reporting. A one-day range is valid |
| Enter two demo payments of ₹100 and ₹158.06 for a ₹258.06 invoice and verify both | Balance goes from ₹258.06 to ₹158.06 to ₹0.00. Repeating a verification must not double-count |
| Add a demo ₹150 expense with no other in-period transactions | Net is ₹108.06. A held deposit never contributes to this number |
| Compare a late payment with its original invoice | Cash follows the payment date. Rent follows the invoice billing month |
| Capture the second payment receipt with Print / Save as PDF | The receipt prints by itself. The invoice separately shows total, paid and remaining balance |
| Export each report and inspect a multi-page result | All matching rows are included for the selected property, including rows on later pages. The header, quotes, commas and values remain readable |
| Print each report from page 2 | The report summary and the visible page print without navigation or unrelated reports |
| Check the manager and resident menus | Neither role sees owner reports. Direct owner report and CSV requests cannot return the data |
| Resize the browser to 320, 390, 768 and 1440 px | Labels and cards remain usable. Wide tables can be scrolled inside their own regions |
| Use Tab and Escape with the small-screen menu | Focus remains visible. Escape closes the open menu and returns focus to its toggle |

## Manual regression checklist

Mark each item only after checking the actual result. Use two simultaneous sessions for conflicting bed assignments. Verify that exactly one request succeeds and a failed request leaves the original allocation intact. For money checks reconcile the payment records, invoice balance and overview after each operation. Skip optional deposit refund actions on any existing property.

## Authentication tests


- [ ] Successful registration.
- [ ] Duplicate email rejection.
- [ ] Invalid email rejection.
- [ ] Invalid phone number rejection.
- [ ] Password mismatch.
- [ ] Valid login.
- [ ] Invalid login.
- [ ] Deactivated account rejection.
- [ ] Logout.
- [ ] Session timeout.
- [ ] Password reset token expiration.
- [ ] Password reset token reuse prevention.

## Authorization tests


- [ ] Resident cannot access owner pages.
- [ ] Manager cannot access unassigned properties.
- [ ] Owner cannot access another owner's property.
- [ ] Resident cannot access another resident's invoices.
- [ ] Unauthorized file downloads are rejected.
- [ ] Direct JSP access is prevented.
- [ ] CSRF requests are rejected.

## Property and room tests


- [ ] Create property.
- [ ] Edit property.
- [ ] Publish and unpublish property.
- [ ] Create room.
- [ ] Automatically generate beds.
- [ ] Reject duplicate room numbers.
- [ ] Reject invalid room capacity.
- [ ] Prevent archiving occupied rooms.
- [ ] Prevent allocation of maintenance beds.

## Allocation tests


- [ ] Submit accommodation request.
- [ ] Approve request.
- [ ] Reserve available bed.
- [ ] Reject unavailable bed.
- [ ] Release expired reservation.
- [ ] Complete check-in.
- [ ] Prevent duplicate active allocation.
- [ ] Prevent simultaneous allocation of the same bed.
- [ ] Transfer resident.
- [ ] Complete check-out.
- [ ] Roll back failed allocation transactions.

## Financial tests


- [ ] Generate monthly invoice.
- [ ] Prevent duplicate invoice generation.
- [ ] Calculate prorated rent.
- [ ] Calculate discounts.
- [ ] Calculate late fees.
- [ ] Verify partial payment.
- [ ] Verify full payment.
- [ ] Reject duplicate payment verification.
- [ ] Reject overpayment.
- [ ] Generate receipt.
- [ ] Reject unauthorized payment reversal.
- [ ] Calculate deposit balance.
- [ ] Calculate deposit refund.
- [ ] Reject excessive deposit deduction.
- [ ] Calculate operating balance correctly.

## Complaint tests


- [ ] Submit complaint.
- [ ] Upload valid attachment.
- [ ] Reject invalid attachment.
- [ ] Assign complaint.
- [ ] Update complaint status.
- [ ] Resolve complaint.
- [ ] Reopen eligible complaint.
- [ ] Preserve complaint history.

## Food, leave, and visitor tests


- [ ] Create weekly food menu.
- [ ] Publish food menu.
- [ ] Submit meal feedback.
- [ ] Reject duplicate feedback.
- [ ] Submit valid leave request.
- [ ] Reject invalid leave dates.
- [ ] Reject overlapping approved leave.
- [ ] Approve visitor.
- [ ] Record visitor check-in.
- [ ] Record visitor check-out.
- [ ] Validate visitor timings.

## Dashboard and report tests


- [ ] Verify occupancy calculations.
- [ ] Verify outstanding rent calculations.
- [ ] Verify collection percentage.
- [ ] Verify property-specific statistics.
- [ ] Verify expense summaries.
- [ ] Verify complaint counts.
- [ ] Verify CSV exports.
- [ ] Verify date filters.

## UI tests


- [ ] Desktop responsiveness.
- [ ] Tablet responsiveness.
- [ ] Mobile responsiveness.
- [ ] Navigation functionality.
- [ ] Form validation.
- [ ] Empty states.
- [ ] Error messages.
- [ ] Button functionality.
- [ ] Orange & Charcoal theme consistency.
- [ ] Correct CSS variable usage.
- [ ] Bootstrap theme override consistency.
- [ ] Keyboard accessibility.
- [ ] Text contrast.
- [ ] Print-friendly receipts.
