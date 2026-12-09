# Import-only database dump

`dssc_reservation_db.sql` is one self-contained MySQL 8.0 dump containing the
complete normalized schema, the `v_reservation_overview` view, reference data,
the starter inventory and the first administrator account.

Use this file when you only want to **import** the database. You do not need to
run `01_schema.sql` or `03_seed_reference_data.sql` afterwards.

> The dump starts with `DROP DATABASE IF EXISTS dssc_reservation_db`, because it
> was created with `--add-drop-database`. Importing it **replaces** an existing
> `dssc_reservation_db`. Back up any data you need first.

## MySQL Workbench

1. Open your local connection.
2. **Server → Data Import**.
3. Choose **Import from Self-Contained File** and select
   `database/dumps/dssc_reservation_db.sql`.
4. Leave **Default Target Schema** empty (the file creates and selects the
   database itself).
5. Click **Start Import**.

## phpMyAdmin

1. Open phpMyAdmin and do **not** select a database.
2. Go to the **Import** tab.
3. Choose the file, keep **SQL** as the format, click **Go**.

## Command line

From the project root:

```bash
mysql -u root -p < database/dumps/dssc_reservation_db.sql
```

On Windows:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\dumps\dssc_reservation_db.sql
```

## Verify the import

```sql
USE dssc_reservation_db;
SHOW FULL TABLES;                               -- 11 tables + 1 view
SELECT COUNT(*) FROM classroom;                 -- 6
SELECT COUNT(*) FROM equipment;                 -- 6
SELECT COUNT(*) FROM reservation;               -- 0
SELECT email, role_id, account_status FROM user;   -- admin@dssc.edu.ph, 3, Active
```

## Sign in

```
Email:    admin@dssc.edu.ph
Password: Admin@123
```

Change this password after the first sign-in.

## When not to use this file

If you must preserve records from the old `Database_Reserve` database, use
`database/02_migrate_from_legacy.sql` followed by
`database/03_seed_reference_data.sql` instead. Importing this dump would replace
that database with an empty one.
