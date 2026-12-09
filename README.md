# DSSC Classroom and Equipment Reservation System

Java 21 + JavaFX 21.0.13 desktop application for the DSSC Reserve office.
Students and faculty book classrooms and borrow equipment; administrators
manage inventory, accounts and reservations. Data lives in MySQL 8.0.

This repository is the completed system, built from
`Reserved-System-Project` (application) and `Database_Reserve` (schema), with
the database normalised and the admin module added.

---

## 1. What the system does

Two independent reservation workflows share one account and one reservation
table header, but never share schedule data:

| Workflow | Required data | Stored in |
| --- | --- | --- |
| Classroom | classroom, date, start time, end time, purpose | `reservation` + `classroom_reservation` |
| Equipment | one or more equipment items with quantities, borrow date/time, return date/time, purpose | `reservation` + `equipment_reservation` + `reservationitem` |

One reservation reserves exactly one kind of resource: **a classroom or
equipment, never both in the same reservation**. The Make Reservation form
rejects a classroom that is selected together with equipment in the cart and
asks the student to keep only one of the two, so there is no combined record.

Roles:

* **Student / Faculty** — register, sign in, browse classrooms and equipment,
  submit either workflow, view details, cancel eligible pending requests.
* **Admin** — dashboard statistics, classroom management, equipment
  management, user activation, reservation approval/rejection with remarks.
  Admins cannot self-register; the first admin comes from the seed script.

All user-visible text is English.

---

## 2. Architecture

```
FXML  ->  Controller  ->  Service (interface)  ->  ServiceImpl  ->  DAO  ->  MySQL
```

| Package | Responsibility |
| --- | --- |
| `com.dssc.model` | Entities (`User`, `Classroom`, `Equipment`, `Reservation`, `ReservationItem`) and table view models |
| `com.dssc.dao` / `dao.impl` | SQL only: prepared statements, transactions, row mapping |
| `com.dssc.service` / `service.impl` | Business rules, validation orchestration, image handling |
| `com.dssc.controller.auth` | JavaFX controllers for login/registration |
| `com.dssc.controller.auth.student` | Student/faculty screens |
| `com.dssc.controller.auth.admin` | Admin screens (dashboard, classrooms, equipment, reservations, users) |
| `com.dssc.database` | `DatabaseConnection` JDBC factory |
| `com.dssc.util` | `SessionManager`, `PasswordUtil`, `DisplayFormat`, `WindowDragHelper` |
| `com.dssc.validation` | Form and schedule validation |
| `src/main/resources` | FXML, CSS and bundled images |

Key wiring:

* `LoginController` → `LoginServiceImpl` (verifies PBKDF2 hash, upgrades legacy
  plain text, checks `account_status`) → `SessionManager` → student or admin shell.
* `AdminDashboardController` loads one content FXML into the shell and keeps
  the active sidebar item highlighted.
* `AdminCatalogServiceImpl` writes classroom/equipment rows and coordinates
  `ImageStorageService` (file first, database second, old file deleted last).
* `AdminReservationServiceImpl` re-checks availability through
  `AdminDAOImpl.isStillAvailable`, which excludes the record being approved.
* `ReservationServiceImpl.createBookings` stores every booking in one
  transaction and rolls back on any failure.

### Object-oriented design

Five pillars, each used by running code rather than by a demo class:

| Pillar | Where it is used |
| --- | --- |
| Abstraction | `AccountType` (abstract account contract), `UserBase` (abstract account data), `ReservationMode` (shared reservation steps), `AdminRefreshable` (abstract admin page), `ScheduleValidator` (shared date/time guards), service and DAO interfaces |
| Inheritance | `AccountType` -> `UserBase` -> `User` -> `StudentUser` / `FacultyUser` / `AdminUser`; `ReservationMode` -> `ClassroomOnlyMode` / `EquipmentOnlyMode`; `ScheduleValidator` -> `ClassroomOnlyValidator` / `EquipmentOnlyValidator`; `AdminRefreshable` -> the five admin content controllers |
| Interfaces | `UserDAO` and the other seven DAO interfaces, the thirteen service interfaces, `ImageFilePicker` |
| Polymorphism | `UserFactory` turns a stored `role_id` into the matching subclass, so `getUserType()`, `isAdministrator()` and `canReserveResources()` dispatch by account type; `LoginController` routes on those calls instead of a role-id switch; `ReservationModeFactory` returns the mode that validates and builds the booking |
| Encapsulation | private fields in `UserBase` with `activate()`, `deactivate()` and `isActive()`; `AccountStatus` owns the Active/Inactive labels; SQL stays inside `dao.impl` |

---

## 3. Database

Database name: **`dssc_reservation_db`** (MySQL 8.0).

Scripts (run in this order):

| File | Purpose |
| --- | --- |
| `database/01_schema.sql` | Full 1NF/2NF/3NF schema for a **fresh** install |
| `database/02_migrate_from_legacy.sql` | Safe migration of the existing database (backs up old rows, copies schedules into child tables, then drops the mixed columns) |
| `database/03_seed_reference_data.sql` | Roles, buildings, categories, starter inventory and the first admin account |
| `database/dumps/dssc_reservation_db.sql` | Single-file import-only dump: schema + view + reference data + starter inventory + first admin. Import this one file and nothing else. |
| `database/legacy/*.sql` | Original dumps, kept as the migration reference and test fixture (passwords masked) |

Normalized structure:

* `reservation` — `reservation_id`, `reservation_code`, `user_id`,
  `reservation_type` (`Classroom`/`Equipment`), `purpose`, `reservation_status`,
  `admin_remarks`, timestamps, `reviewed_by`, `reviewed_at`. The matching
  child row is inserted in the same DAO transaction. Exactly one child is an
  application rule, not a database constraint: there is no
  `fk_reservation_type`.
* `classroom_reservation` — 1:1 child (`reservation_id` is PK+FK) with
  `classroom_id`, `reservation_date`, `start_time`, `end_time`.
* `equipment_reservation` — 1:1 child with `borrow_date`, `borrow_time`,
  `return_date`, `return_time`.
* `reservationitem` — one row per equipment line
  (`equipment_reservation_id`, `equipment_id`, `quantity`), unique per pair.
* `v_reservation_overview` — read model joining the header, user, role,
  classroom and equipment periods for screens and reports.

Availability rules

* Classroom: overlapping `Pending`/`Approved` records on the same room block a
  new slot.
* Equipment: one stock pool for every date. Available stock =
  `total_quantity` minus every quantity committed to `Pending`/`Approved`
  reservations. The booking check refuses a request that would exceed it, so
  the same unit cannot be promised twice on different dates. Stock is never
  stored twice.
* `Rejected` and `Cancelled` release resources automatically.
* Approving re-checks while excluding the record itself.
* A booking locks the classroom or equipment row while it re-checks and inserts,
  and approval locks the reservation plus its resources and only flips a row
  that is still `Pending`. Two customers submitting at the same instant cannot
  both win the same slot or over-commit stock.

Passwords are salted PBKDF2-SHA256 hashes (`pbkdf2$iterations$salt$hash`).
Existing plain-text rows are accepted once and upgraded on the next login.

---

## 4. Running it (IntelliJ IDEA)

1. Open the project folder as a Java project (the included `pom.xml` documents
   the dependencies; the original IntelliJ layout is preserved).
2. Project SDK: **JDK 21**. Add the JavaFX 21.0.13 SDK as a library and set VM
   options `--module-path <javafx-sdk>/lib --add-modules javafx.controls,javafx.fxml,javafx.swing`.
3. Add the library `mysql-connector-j-9.5.0.jar` (Maven resolves it). No extra
   image libraries are needed: image validation uses the JDK's ImageIO.
4. Create the database. Easiest: import the single file
   `database/dumps/dssc_reservation_db.sql` (creates the schema, view, seed and
   admin). Manual alternative: run `01_schema.sql` then
   `03_seed_reference_data.sql` for a new install, or
   `02_migrate_from_legacy.sql` then the seed for the existing database.
   See `database/dumps/README.md` for Workbench, phpMyAdmin and command-line
   import steps.
5. Set the connection (never hard-coded):

   ```
   DSSC_DB_URL=jdbc:mysql://localhost:3306/dssc_reservation_db?useSSL=false&serverTimezone=Asia/Manila
   DSSC_DB_USER=root
   DSSC_DB_PASSWORD=<your password>
   DSSC_IMAGES_DIR=<optional folder for images>
   ```

   The same names work as JVM properties (`-Ddssc.db.url=...`).
6. Run `com.dssc.Main`.

Seeded administrator: `admin@dssc.edu.ph` / `Admin@123` — change it after the
first sign-in.

---

## 5. Images (one primary image per record)

* Stored outside MySQL under `DSSCReserve/images/classrooms` and
  `DSSCReserve/images/equipment`; only the relative path is saved in
  `classroom.image_path` / `equipment.image_path`.
* Upload, preview, replace and remove are supported. Editing unrelated fields
  keeps the current image. A replacement deletes the old file only after the
  database update succeeds.
* Display always uses `Image.preserveRatio = true` with bounded
  `fitWidth`/`fitHeight`, so images are centred, complete, never cropped,
  stretched or zoomed. A generated placeholder appears when no image exists.
* Formats: **PNG, JPG and JPEG only**. The file chooser lists just those
  extensions, and the upload is also validated by decoding the actual image
  content, so a renamed file is judged by its bytes. BMP, GIF, WebP, TIFF,
  HEIC, AVIF, SVG and all other formats are rejected with the English message
  "Unsupported image format. Please choose a PNG, JPG, or JPEG image."
* Validation and processing use the JDK's `ImageIO`; display uses JavaFX
  `Image`/`ImageView`. Images that need downscaling are re-encoded as PNG.

---

## 6. Tests

`src/test/java/com/dssc/test/DatabaseIntegrationTest.java` applies the real SQL
files to a real MySQL 8.0 server and drives the production DAOs/services:

* migration preservation and schema normalisation;
* registration, PBKDF2 hashing, login, inactive accounts, legacy upgrade;
* classroom CRUD, duplicate codes, deletion guards, status toggle;
* image upload, proportional resize, replace, remove; PNG/JPG/JPEG accepted;
  BMP, GIF, TIFF and a BMP renamed to `.png` rejected by content;
* equipment CRUD, live availability, stock floor;
* classroom booking, overlap and past-date rejection;
* equipment-only booking with multiple items, overbooking and period checks;
* admin approve/reject/cancel, reviewer stamping, re-check and stock release;
* student cancellation, dashboard counters and recent lists;
* static FXML validation (controller classes, `onAction` handlers, stylesheets).

Additional suites:

* `FreshInstallTest` — `01_schema.sql` + seed on an empty server, table/view
  checks, seeded admin sign-in.
* `DumpImportTest` — drops the database, imports only
  `database/dumps/dssc_reservation_db.sql`, then checks the 11 tables, the
  view, seed counts and the seeded administrator sign-in.
* `ReservationConflictConcurrencyTest` — runs the booking and approval services
  from two threads at once: exactly one of two simultaneous classroom bookings
  is stored, simultaneous equipment requests never exceed the stock, and two
  overlapping records are never both approved.
* `UiSmokeTest` — starts the JavaFX toolkit headlessly (Monocle) and loads all
  14 main screens with their controllers, CSS and database calls.
* `UiInteractionTest` — drives the real controls headlessly (Monocle), pressing
  the same buttons a user presses and confirming the rows afterwards. Covers:
  creating a classroom and an equipment item with an image upload, a student
  submitting a classroom-only and an equipment-only request, an admin
  approving one request and rejecting the other with remarks, and a student
  opening My Reservations and confirming the cancel dialog for a pending
  equipment request (checking that its committed stock is released) and for a
  pending classroom request (checking that the time slot becomes available
  again). Modal alerts and the custom cancel dialog are answered by the test.

`UiInteractionTest`, `FreshInstallTest` and `DumpImportTest` rebuild the
`dssc_reservation_db` database, so never point them at a database you want to
keep.

Run (Linux example, MySQL on port 3307):

```
java -Ddssc.db.url="jdbc:mysql://127.0.0.1:3307/dssc_reservation_db?useSSL=false&allowPublicKeyRetrieval=true" \
     -Ddssc.db.user=root -Ddssc.db.password= \
     --module-path <javafx-sdk>/lib --add-modules javafx.controls,javafx.fxml,javafx.swing \
     -cp "out:out-test:libs/*" com.dssc.test.DatabaseIntegrationTest .
```

The suite prints `PASS`/`FAIL` per check and exits non-zero on any failure.

Headless UI run (Monocle is a test-only jar, not an application dependency):

```
java -Dglass.platform=Monocle -Dmonocle.platform=Headless -Dprism.order=sw -Djava.awt.headless=true \
     -cp "out:out-test:libs/*:<javafx-sdk>/lib/*:src/main/resources" \
     com.dssc.test.UiSmokeLauncher

java -Ddssc.images.dir=/tmp/dssc-ui-images \
     -Dglass.platform=Monocle -Dmonocle.platform=Headless -Dprism.order=sw -Djava.awt.headless=true \
     -cp "out:out-test:libs/*:<javafx-sdk>/lib/*:src/main/resources" \
     com.dssc.test.UiInteractionLauncher .
```

`UiInteractionTest` opens real `Alert` dialogs, so the machine must have working
JavaFX font libraries. Desktop Linux provides them; a minimal container needs
FreeType, fontconfig, Pango and a font installed.

Latest local results (MySQL 8.0.45, JDK 21.0.13, JavaFX 21.0.13):

| Suite | Result |
| --- | --- |
| Fresh install | 20 / 20 passed |
| Import-only dump | 24 / 24 passed |
| Migration + database/application integration | 94 / 94 passed |
| Reservation conflict concurrency (two threads) | 9 / 9 passed |
| Headless JavaFX screen load | 14 / 14 passed |
| Headless JavaFX interaction (clicks + database rows) | 95 / 95 passed |

---

## 7. Known limitations

* All 14 main screens were instantiated headlessly (controllers, FXML, CSS,
  database calls), and the key flows were clicked through by
  `UiInteractionTest`, but the rendered pixels were not visually compared
  against the screenshots because this environment has no display. Open the app
  in IntelliJ for a visual pass.
* HEIC/AVIF/SVG decoding is not integrated (see section 5).
* The packaged legacy SQL dump has masked password literals; the real account
  passwords remain only in the live database and are upgraded to hashes on
  first login.
* The migration was exercised against the provided legacy dump; run it on a
  copy of the production database before applying it there.
