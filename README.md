# DailyNest – Mini Convenience Store Cashier System

Java Swing POS with a MySQL database and separate **Administrator** and **Cashier** logins.

## Setup

The ZIP uses a flat source layout: Java files are in the project root and declare `package dailynest;`. Do not move individual files unless you also update the build scripts.

1. Install JDK 17+ and MySQL 8 (or MariaDB) and start the server.
2. Download **MySQL Connector/J** from the official MySQL website and copy `mysql-connector-j-x.y.z.jar` into the `lib/` folder.
3. Edit `db.properties` with your MySQL user and password.
4. Run `build.bat` then `run.bat` (Windows), or `./build.sh` then `./run.sh` (macOS/Linux).

The database `dailynest`, its tables, and starter data are created automatically on first run (`schema.sql` is provided for reference).

## First-run accounts

The first-run demo accounts are created only when the users table is empty. Change both passwords immediately after the first login. Passwords are stored using PBKDF2-HMAC-SHA256. Existing accounts created by older versions using salted SHA-256 are upgraded automatically after a successful login.

| Portal | Username | Initial password |
|---|---|---|
| Administrator | admin | admin123 |
| Cashier | cashier | cashier123 |

## Important notes

- MySQL is the primary database. Excel is supported through CSV exports, not as the live database.
- Use a dedicated MySQL account instead of `root` for any deployment beyond a local classroom demonstration.
- The application automatically adds a nullable `cashier_id` column to older sales tables and backfills historical rows only when a cashier's full name uniquely identifies one account.
- The application uses a local desktop architecture and requires MySQL to be running.

## Features

- Separate Administrator and Cashier login portals.
- Admin dashboard graphs, product management, inventory status, reports, and user accounts.
- Daily, weekly, monthly, and yearly report filters.
- CSV export compatible with Microsoft Excel.
- Cashier product search, cart, discounts, automatic totals and change, Cash/GCash/Card payment, printable receipts, and daily transaction history.
