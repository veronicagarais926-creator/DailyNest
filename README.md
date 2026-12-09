# DailyNest – Mini Convenience Store Cashier System

Java Swing POS with a MySQL database and separate **Administrator** and **Cashier** logins.

## Setup
1. Install JDK 17+ and MySQL 8 (or MariaDB) and start the server.
2. Download **MySQL Connector/J** (https://dev.mysql.com/downloads/connector/j/, "Platform Independent")
   and copy `mysql-connector-j-x.y.z.jar` into the `lib/` folder.
3. Edit `db.properties` with your MySQL user/password.
4. Run `build.bat` then `run.bat` (Windows) or `./build.sh` then `./run.sh` (Mac/Linux).

The database `dailynest`, its tables and starter data are created automatically on first run
(`schema.sql` is there only for reference).

## Default accounts (change the passwords after first login)
| Portal        | Username | Password    |
|---------------|----------|-------------|
| Administrator | admin    | admin123    |
| Cashier       | cashier  | cashier123  |

## Features (from the proposal)
- Login: separate Administrator / Cashier tabs; an account can only sign in on its own portal
- Admin: dashboard graphs, product management (add / edit / delete / restock), inventory status,
  reports (Details, Summary, Statistics) by Daily / Weekly / Monthly / Yearly, Excel (CSV) export, user accounts
- Cashier: product search / code entry, cart, discounts (Senior/PWD 20%, Promo 10%, custom), automatic total and
  change, Cash / GCash / Card, printable receipt, inventory deducted on every sale, own daily transactions
