# StayMate

**A Java web application for managing paying guest accommodation and hostels.**

StayMate follows a resident from their first room request to final checkout. Owners can see which beds are free, review payments and track operating cash flow. Managers handle day-to-day requests at assigned properties. Residents can check bills and download receipts from their own dashboard.

[Local setup](docs/setup.md) · [Architecture and database diagrams](docs/architecture.md) · [Report definitions](docs/phase9-10.md) · [Testing](docs/testing-checklist.md)

![Owner dashboard with an occupancy chart and six months of cash flow](docs/screenshots/owner.png)

*The screenshots use fictional demo records.*

## What each user can do

| Workspace | Main tasks |
| --- | --- |
| Public directory | Search properties, review facilities and check room availability |
| Resident | Request a stay, follow invoices, view receipts, raise complaints and request leave |
| Manager | Review requests, manage beds, track visitors and coordinate daily services at assigned properties |
| Owner | Manage properties, staff and stays, verify payments, track deposits and expenses, and export reports |

## How a stay works

1. A resident requests accommodation. Staff select an available bed and approve the request inside a database transaction.
2. Check-in links the resident to the bed. The initial invoice accounts for the number of days in the month.
3. Staff verify payments made outside StayMate. A verified payment produces a printable receipt and reduces the invoice balance.
4. A transfer preserves the earlier allocation. Checkout recalculates rent, records any deposit settlement and releases the bed.

Refunds and payments are ledger records. StayMate does not move money or connect to a payment gateway.

## Start locally

Use a JDK 17 or 21, Maven 3.9, MySQL 8 with TLS and Tomcat 10.1. Follow [the installation steps](docs/setup.md) to create a fresh database and configure `STAYMATE_DB_PASSWORD`. Users with an existing installation should leave their database intact.

```sh
mvn clean verify
```

Copy `target/StayMate.war` to Tomcat's `webapps` folder and start Tomcat. Open [StayMate on port 8080](http://localhost:8080/StayMate/) or use the port configured in Eclipse.

## Design

| Layer | Implementation |
| --- | --- |
| Web | Jakarta Servlets, JSP, JSTL, Bootstrap 5, JavaScript and Chart.js |
| Application | Java services enforce workflow rules and coordinate changes on a shared connection |
| Persistence | JDBC prepared statements, HikariCP and MySQL with 33 tables |
| Delivery | Maven WAR, Tomcat 10.1 and a GitHub Actions build |

A property lock serializes changes to its inventory. Database constraints also guard against two live allocations for the same bed or resident. A unique resident, property and month combination prevents duplicate monthly invoices.

## Reporting

Owners can view occupancy, rent collection, expenses, cash flow, resident history and complaints. The reports support CSV export and browser printing. Rent collection groups invoices by billing month. Cash flow uses transactions in the selected date range. Refundable deposits are tracked separately.

![Rent collection report with date filters, export controls and a monthly payment chart](docs/screenshots/reports.png)

## Manager workspace

![Assigned property shift checklist and live bed availability](docs/screenshots/manager.png)

[View the mobile layout](docs/screenshots/mobile.png)

## Verification

The local Phase 10 Maven run passed 44 tests. [The SQL verification script](database/verify-9-10.sql) checks table count, nine data consistency rules and property totals. Database integration checks require a separate disposable instance. See [the testing guide](docs/testing-checklist.md) for details.
