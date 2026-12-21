# StayMate • Phases 4 and 5

## Upgrade your working Phase 3 installation

This is a combined update for the existing Maven project. The ZIP opens directly to the files you need. Use one installation and retain the existing database, user credentials and Tomcat environment.

1. Stop Tomcat from Eclipse → Servers. Make a backup of the current project and export staymate_db in Workbench before applying changes. Extract the ZIP to a temporary folder outside Eclipse.
2. Open the existing StayMate folder that contains pom.xml. Copy src, database, docs and pom.xml from the extracted folder into it. Merge folders and replace matching files after checking docs/changed-files.txt for personal edits. Avoid creating a second StayMate inside the first one. Leave build alone when using Eclipse.
3. In MySQL Workbench open the existing local administrator connection. Open database/phase4-5.sql with Ctrl+Shift+O and run the whole script with Ctrl+Shift+Enter. The original 26 tables plus property_photo_data, resident_photo_data and checkout_settlements give 29 tables on a standard installation. Check for green ticks. The script adds tables and grants to staymate_check@localhost. It does not change passwords, delete existing tables or reload sample rows. Skip all previous SQL scripts. The optional database/verify-4-5.sql only reads data.
4. Select StayMate in Eclipse and press F5. Press Alt+F5, select StayMate, update project configuration from pom.xml and click OK. Wait for Maven downloads. Run As → Maven build… → Goals → verify. Expect BUILD SUCCESS and 18 tests. The JSP 3.1.1 API is included with provided scope. Keep Apache Tomcat 10.1 selected in Project Properties → Targeted Runtimes.
5. Retain STAYMATE_DB_PASSWORD, STAYMATE_DB_PORT and STAYMATE_MAIL_MODE in the Tomcat launch configuration. Publish StayMate from Servers, then start Tomcat. Open http://localhost:8081/StayMate/properties and refresh with Ctrl+F5. Sign in again after restarting. The optional build/StayMate.war is for a separate standalone Tomcat with the same configuration. Deploy only one copy.

## First test with the accounts you already created

Use fictional information. Separate browser profiles keep owner, manager and resident sessions independent.

1. Owner → Add property → Create draft. Try a PG in Hyderabad, two floors, mixed accommodation and Wi-Fi. Set reservation hours to 48. A draft stays out of public results.
2. Rooms & beds → Add room. Enter 204 on floor 2, capacity 3, monthly rent ₹9,000 and deposit ₹4,000. Three available beds should appear. Try the same number again to check duplicate handling. Toggle maintenance on one free bed and restore it.
3. Property settings → optionally add a JPG, PNG or WebP photo, select the cover, assign an existing active manager by email, then Publish. The demo manager is kavita3@example.invalid. A manager may work only on assigned properties. The owner controls publishing, property settings, room creation, archiving and deposit deductions.
4. In another browser open Find a stay and search for the property. Filter by sharing and rent. Sign in as a resident without an active allocation. Open the listing again, select sharing, enter a duration and submit Request accommodation. Inspect the resident dashboard. Save profile and emergency contact information. A private photo is optional.
5. Owner or assigned manager → Requests → choose a free bed → Approve & reserve. The bed becomes reserved. An approval holds the bed for the configured period. Expiry runs on the next listing or dashboard request. Use the resident dashboard to check the message. A repeated request for the same property should be blocked.
6. Requests → Confirm check-in. Confirm the actual date, agreed rent and deposit, amount received and identity check. Use only demo data. Check the resident directory, occupied count and first invoice. Use Residents → transfer to a free bed. Expect one active bed, the old bed to become available and the transfer to remain in history.
7. Resident → Request check-out. For a same-day demo, choose today. Owner → Check-outs → review the notice and confirm a waiver if applicable. With ₹4,000 received, ₹100 deducted and ₹3,000 recorded as refunded, the remaining deposit refund is ₹900. Enter a reason and refund reference. Confirm the bed becomes available. No funds move through this application.
8. Run database/verify-4-5.sql. Review inventory and investigate any rows in the last three result grids. An empty grid means no mismatch was detected for that check.

## Implementation map

- The security filter checks the session, role and CSRF token. WorkspaceServlet handles public discovery, details, image responses and the three role dashboards. JSPs in WEB-INF/views/stays and reusable tags in WEB-INF/tags render the results. Bootstrap, stays.css, stays.js and Chart.js provide responsive styling and occupancy charts.
- WorkspaceDao reads listings and dashboard data. StayDao binds JDBC parameters on the current connection. StayService authorizes changes and records audit events. PropertyService manages listings, images, rooms and manager assignments. AccommodationService handles requests, allocation history, deposits and checkout.
- Each staff operation locks the selected property and rechecks the assignment. Approval uses a conditional bed update. Check-in, transfer and departure group related changes in a transaction. Allocation history links transfers through previous_allocation_id. A failed operation rolls back.
- The application stores decoded and re-encoded images in MySQL. The upload limit is 5 MB and 16 megapixels per image. Profile photos are accessible to their own resident. Property photos follow listing visibility. Use local test data and keep backups private.

## Current boundaries

- Room number and capacity stay fixed once beds exist. Archive an empty room and create a replacement with a different number to change capacity. Archiving preserves history. The app allows ten active properties per owner, 200 active or maintenance rooms per property, and ten photos per property.
- Residents may have up to five pending requests. The default 48-hour limit starts at approval. Check-in and transfer take effect today in Indian time. A transfer changes rent for future invoices. A second check-in at the same property with an existing invoice for that month is blocked.
- The first invoice uses inclusive days divided by calendar days in the month, rounded to paise. Checkout can reduce unpaid base rent or record a credit against previously paid rent. Outstanding rent and outstanding deposit refunds are separate balances. Recurring billing, payment verification and actual payouts are outside this update.
- Manager assignment uses an existing manager account. This update does not send invitation emails. Keep the Phase 3 local reset outbox for private development.

## If something goes wrong

- An old dashboard usually means the old module is still deployed. Confirm the project root, refresh and publish in Eclipse, then restart Tomcat. Verify the context is /StayMate.
- For JSP type errors, update Maven and confirm Tomcat 10.1 is targeted. Check the JSP dependency is present only once. For database errors, open /StayMate/hello and check the Eclipse console. Error 1045 points to the login configuration. For 1142 or 1146, check grants and the new tables on the same MySQL instance used by Tomcat.
- For a denied request, sign in again and verify the role and assigned property. An unavailable bed may have been reserved in another session. Refresh the request before selecting another bed.
- To revert just the application, stop Tomcat and restore your Phase 3 project backup. The extra tables can stay. Restoring an older database backup would discard later changes, so review data first.
