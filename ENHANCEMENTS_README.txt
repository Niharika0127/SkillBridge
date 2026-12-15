SKILLBRIDGE – ENHANCED BUILD
============================

Existing project code and package names have been retained. The following modules were added:

1. AnalyticsService: console dashboard using Stream API, collectors, maps and sorting.
2. CsvExportService: live database exports for students, teachers, skills, bookings, reviews and statistics.
3. CsvImportService: transactional student CSV import and skill CSV import with validation and duplicate rejection by database constraints.
4. AvailabilitySlot, AvailabilityDAO and AvailabilityService: teacher availability CRUD.
5. Notification and NotificationDAO/Service: persistent notification history and read status.
6. Admin menu integration for analytics, CSV reports, availability, notifications, imports and CSV backup.
7. Database schema additions: teacher_availability, notifications and triggers for booking status changes and new messages.

SETUP
-----
1. Back up your existing skillswap database first.
2. Run database/skillswap_schema.sql against MySQL. It uses CREATE TABLE IF NOT EXISTS for the existing and new tables. The trigger section recreates its two triggers.
3. Confirm src/main/resources/db.properties has your local MySQL credentials.
4. Run RUN_APP.bat as before.

CSV IMPORT FORMATS
------------------
Students CSV header:
name,email,password,department,bio

Skills CSV header:
skill_name,category

Password values imported for students are stored as supplied in password_hash. For this reason, supply a value hashed using the same PasswordUtil algorithm used by this project; do not use plain-text passwords.

CSV EXPORTS
-----------
Generated files are written to the reports folder in the project working directory. CSV fields are quoted and embedded quotes are escaped, making them suitable for Excel import.

AVAILABILITY
------------
Admin menu > Teacher Availability Management supports add/list/mark available/mark unavailable/remove. These are persistent records. The existing booking confirmation unique constraint continues to protect confirmed teacher/time collisions. Availability records are currently managed as a catalogue and are not yet a mandatory gate in the existing student booking flow.

NOTIFICATIONS
-------------
The database triggers append notifications when booking status changes and when a message is inserted. The admin notification centre can inspect a user's history and mark a notification read. Existing messages and booking workflows remain intact.

BACKUP
------
Database Backup (CSV) exports each supported table/report to timestamped CSV files. This is a logical data export, not a binary MySQL dump. Restore/import is provided for student and skill CSV files; booking/review restore is intentionally not exposed because their foreign-key relationships require validated parent records.

BUILD VALIDATION
----------------
All Java source files compiled successfully with the bundled MySQL Connector/J JAR using javac. A live database integration test requires a configured and running MySQL server.
