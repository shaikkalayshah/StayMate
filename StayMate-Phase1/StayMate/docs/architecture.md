# StayMate architecture and user flows

## Request path

```mermaid
flowchart TD
    Browser[Browser] --> Filter[SecurityFilter]
    Filter --> Auth[Account servlets]
    Filter --> Workspace[WorkspaceServlet]
    Auth --> Services[Service layer]
    Workspace --> Services
    Workspace --> Reports[OwnerReports and AnalyticsDao]
    Services --> DAO[Application DAOs]
    Reports --> DAO
    DAO --> Pool[HikariCP and JDBC]
    Pool --> DB[(MySQL staymate_db)]
    Workspace --> Views[JSP and JSTL under WEB-INF]
    Workspace --> CSV[Filtered CSV stream]
    Views --> UI[HTML, local CSS and chart scripts]
```

Account servlets handle registration, sign-in, sign-out and recovery. The session identifies the actor. User-supplied property IDs are checked against ownership or an active manager assignment. Services validate state changes inside database transactions. The reporting path selects queries from a fixed list, binds filter parameters, and produces a detail page or a CSV from the same column definitions. A paged web result fetches one extra record to decide whether to show **Next page**.

The root application path is `/StayMate`. The public directory uses `/properties` and `/property/details`. Staff and residents use `/owner/dashboard`, `/manager/dashboard` and `/resident/dashboard`. Owner reports use the existing dashboard route with `tab=reports`. Restricted JSPs remain inside `WEB-INF`. Authentication and authorization are enforced on the server.

## User journeys

1. **Owner** signs in, adds a property and rooms, reviews generated beds, optionally assigns an existing manager and publishes the listing. Photos are optional.
2. **Resident** finds the listing, selects a sharing preference and submits a request. The property team can decline or reserve an available bed. A reservation is time-limited.
3. **Owner or assigned manager** completes check-in. The allocation records agreed terms, the bed becomes occupied and billing begins. Transferring a resident links old and new allocation records.
4. **Resident** checks invoices and payments. Staff record or verify payment. A verified payment has a receipt. Partial payments leave a balance until the full invoice is covered.
5. **Active resident** uses the daily services for complaints, meal feedback, leave and visitors. Staff manage these requests and publish announcements. Residents review updates in their account.
6. **Check-out** records the departure and any approved settlement. The bed becomes available. Any pending refund and outstanding rent are tracked separately. The former resident keeps access to history.
7. **Owner** uses Overview for current activity and Reports for detail by date and property. The manager sees assigned-property operations. The resident sees personal records.

## Database relationships

These diagrams group the 33 tables by business area. They highlight the main links. The SQL files are authoritative for exact foreign keys, composite keys, unique constraints, audit fields and optional columns. Tables repeated across diagrams refer to the same entity.

### Accounts and property access

```mermaid
erDiagram
    users ||--o{ properties : owns
    users ||--o{ property_managers : manages
    properties ||--o{ property_managers : assigns
    properties ||--o| property_settings : configures
    properties ||--o{ property_amenities : offers
    properties ||--o{ property_images : lists
    property_images ||--o| property_photo_data : stores
    users ||--o| resident_profiles : has
    users ||--o| resident_photo_data : stores
    users ||--o{ password_reset_tokens : requests
    users ||--o{ operation_keys : submits
    users |o--o{ audit_logs : acts
    properties |o--o{ audit_logs : concerns
```

### Rooms, stays and departures

```mermaid
erDiagram
    properties ||--o{ rooms : contains
    rooms ||--o{ beds : contains
    properties ||--o{ accommodation_requests : receives
    users ||--o{ accommodation_requests : submits
    beds |o--o{ accommodation_requests : reserves
    users ||--o{ allocations : occupies
    beds ||--o{ allocations : records
    allocations |o--o{ allocations : precedes
    allocations ||--o{ checkout_requests : ends
    checkout_requests ||--o| checkout_settlements : settles
```

### Financial records and attachments

```mermaid
erDiagram
    allocations ||--o{ invoices : bills
    invoices ||--o{ payments : receives
    invoices ||--o{ billing_events : tracks
    allocations ||--o{ deposit_transactions : holds
    properties ||--o{ expenses : incurs
    service_files |o..o{ payments : proof
    service_files |o..o{ expenses : evidence
    service_files |o..o{ complaints : attachment
```

The dashed links are application lookups. The attachment path stores a file key. The application checks the underlying record before serving the file.

### Daily services and updates

```mermaid
erDiagram
    allocations ||--o{ complaints : reports
    complaints ||--o{ complaint_updates : tracks
    properties ||--o{ food_menus : publishes
    food_menus ||--o{ food_feedback : receives
    users ||--o{ food_feedback : submits
    allocations ||--o{ leave_requests : requests
    properties ||--o{ visitors : receives
    users ||--o{ visitors : hosts
    properties ||--o{ announcements : posts
    users ||--o{ notifications : receives
    users ||--o| resident_preferences : configures
```
