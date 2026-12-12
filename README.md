# Savanna Mart: E-commerce System (Java + MySQL)

A console e-commerce application written in Java. It manages a product catalogue, customer registration, shopping carts, discounts, delivery options, payments (M-Pesa and card), orders and receipts.

All data (products, customers, orders, stock levels) is stored in a **MySQL** database using **plain JDBC**, so it is still there the next time the program runs.

The project also keeps its original in-memory version, so the same code can run with or without a database.

---

## Table of contents

1. [What the project does](#1-what-the-project-does)
2. [What you need before you start](#2-what-you-need-before-you-start)
3. [Setup, step by step](#3-setup-step-by-step)
4. [Building and running](#4-building-and-running)
5. [Running in IntelliJ IDEA](#5-running-in-intellij-idea)
6. [Running the tests](#6-running-the-tests)
7. [Project structure](#7-project-structure)
8. [Database design](#8-database-design)
9. [How the design works](#9-how-the-design-works)
10. [Troubleshooting](#10-troubleshooting)
11. [Known limitations](#11-known-limitations)

---

## 1. What the project does

| Feature | Details |
|---|---|
| Products | Three categories: **Physical** (weight, stock, shipped), **Digital** (instant download), **Subscription** (monthly, quarterly or yearly pricing) |
| Customers | Registration with name, email and phone; duplicate emails are refused |
| Shopping cart | Each customer owns a cart; adding the same product again increases the quantity |
| Discounts | Bulk discount (7% for 5 or more items) and seasonal campaign discounts |
| Delivery | Standard (cheaper, slower) and Express (faster, dearer), charged by weight; digital-only orders pay no delivery |
| Payments | M-Pesa (number and limit checks) and card (Luhn check and expiry check). Both are **simulated**; no real money moves |
| Orders | Checkout checks stock, applies discount, adds delivery, takes payment, reduces stock and records the order |
| Receipts | Printed receipts and order summaries |
| Database | Everything is saved to MySQL; checkout is a single **transaction** (all or nothing) |

---

## 2. What you need before you start

| Requirement | Version | Where to get it |
|---|---|---|
| **JDK** (Java Development Kit) | 17 or newer | https://adoptium.net |
| **MySQL Server** | 8.0 or newer | https://dev.mysql.com/downloads/mysql/ |
| **MySQL Workbench** (to run the SQL scripts) | any recent version | https://dev.mysql.com/downloads/workbench/ |
| **MySQL Connector/J** (the JDBC driver, a `.jar` file) | 8.x or 9.x | https://dev.mysql.com/downloads/connector/j/ |
| An IDE (optional) | IntelliJ IDEA, Eclipse, VS Code | Any one is fine |

To check Java is installed, open a terminal (Command Prompt, PowerShell, or Terminal) and run:

```
java -version
javac -version
```

Both commands must print a version of 17 or higher. If `javac` is not found, you installed a JRE instead of a JDK; install the JDK.

---

## 3. Setup, step by step

You do these steps **once**.

### Step 1: Get the code

```
git clone https://github.com/itsgigii/Ecommerce-system.git
cd Ecommerce-system
```

(Or click **Code → Download ZIP** on GitHub and unzip it.)

### Step 2: Add the MySQL driver

1. Go to https://dev.mysql.com/downloads/connector/j/
2. Under *Select Operating System*, choose **Platform Independent**.
3. Download the **ZIP Archive** and unzip it.
4. Inside, find the file named like `mysql-connector-j-9.1.0.jar`.
5. Copy that `.jar` into the project's **`lib/`** folder.

The jar is not stored in this repository, so every person who clones the project does this step.

### Step 3: Create the database

1. Open **MySQL Workbench** and double-click your local connection (for example *Local instance MySQL80*). Enter your **root** password.
   The script tab must show a connection. If the tab says *unconnected*, the lightning-bolt button will not work.
2. Open `database/01_create_database_and_user.sql` with **File → Open SQL Script**.
3. **Change `change_me` to a password of your own** (this is the password the Java app will use).
4. Press the **lightning bolt** button to run it. This creates the `savanna_mart` database and a limited user called `savanna_app`.
5. Open `database/02_schema.sql` and run it the same way. This creates the four tables.
6. In the Workbench Navigator, click the refresh icon next to **Schemas**. You should see `savanna_mart` containing `customers`, `products`, `orders` and `order_items`.

### Step 4: Tell the app how to connect

1. In the project folder, copy `db.properties.example` and name the copy **`db.properties`**.
2. Open it and set the password to the one you chose in Step 3:

```properties
db.url=jdbc:mysql://localhost:3306/savanna_mart?useSSL=false&allowPublicKeyRetrieval=true
db.user=savanna_app
db.password=YOUR_PASSWORD_HERE
```

`db.properties` is listed in `.gitignore`, so your password is never uploaded to GitHub.

> Prefer environment variables? Set `DB_URL`, `DB_USER` and `DB_PASSWORD` instead. They override the file.

Setup is finished. Next, build and run.

---

## 4. Building and running

Open a terminal **in the project folder**.

### Windows (Command Prompt or PowerShell)

```
build.bat
run.bat StoreAppDb
```

In PowerShell, write `.\build.bat` and `.\run.bat StoreAppDb`.

### macOS or Linux

```
./build.sh
./run.sh StoreAppDb
```

If you get "permission denied", run `chmod +x build.sh run.sh` once.

### Which class do I run?

The project has several `main` methods. **`StoreAppDb` is the main program.**

| Class | Purpose | Needs MySQL? |
|---|---|---|
| `StoreAppDb` | The full application: loads and saves everything in MySQL | Yes |
| `StoreApp` | The original demo; keeps everything in memory only | No |
| `ShopTests` | Original tests (inheritance, interfaces, polymorphism, checkout) | No |
| `DatabaseTests` | Tests for the JDBC layer (saving, loading, transactions) | Yes |

### What you should see

The first time you run `StoreAppDb`, the catalogue table is empty, so the program saves seven starter products, then prints the catalogue, registers two customers, places three demo orders, shows a failed-payment example, and lists all orders.

Run it a second time: the customers and previous orders are loaded from MySQL, and new orders get the next numbers (ORD-1004 and so on).

### Starting over

The demo products have limited stock, so after several runs an order may report *not enough stock*. To reset, run `database/03_reset_data.sql` in Workbench. The next run re-creates the starter products.

---

## 5. Running in IntelliJ IDEA

1. **File → Open**, then choose the project folder.
2. Right-click the project folder → **Mark Directory as → Sources Root** (the folder turns blue).
3. **File → Project Structure → Project**: choose your JDK as the SDK (17 or newer).
4. **File → Project Structure → Libraries → + → Java**: select the MySQL jar in `lib/`, then OK.
5. Open `StoreAppDb.java` and click the green arrow next to `public static void main`, then **Run 'StoreAppDb.main()'**.
6. If it cannot find `db.properties`: **Run → Edit Configurations**, select `StoreAppDb`, and set **Working directory** to the project folder.

Eclipse and VS Code work the same way: add the jar from `lib/` to the project's classpath and set the working directory to the project folder.

---

## 6. Running the tests

```
run.bat ShopTests         (Windows, no database needed)
run.bat DatabaseTests     (Windows, needs MySQL)
```

On macOS/Linux use `./run.sh` instead of `run.bat`.

- `ShopTests` should end with `Passed: 14  Failed: 0`.
- `DatabaseTests` should end with `7 passed, 0 failed`. It only touches rows whose ids start with `T-` and deletes them afterwards, so your own data is safe.

---

## 7. Project structure

```
Ecommerce-system/
├── StoreAppDb.java            Main program (MySQL version)
├── StoreApp.java              Original in-memory demo
├── ShopTests.java             Tests without a database
├── DatabaseTests.java         Tests for the database layer
│
├── Product.java               Abstract base class
│   ├── PhysicalProduct.java
│   ├── DigitalProduct.java
│   └── SubscriptionProduct.java
├── Customer.java, ShoppingCart.java, CartItem.java, Order.java
├── Catalogue.java, CustomerRegistry.java, OrderService.java
│
├── PaymentMethod.java         Interface:  MpesaPayment, CardPayment, RecordedPayment
├── DeliveryMethod.java        Interface:  StandardDelivery, ExpressDelivery
├── DiscountPolicy.java        Interface:  BulkDiscount, SeasonalDiscount
├── ReceiptGenerator.java, Money.java, OrderException.java
│
├── Database.java              Opens connections (plain JDBC DriverManager)
├── DataAccessException.java   Wraps SQL errors
├── ProductRepository.java     Interfaces describing what to save and load
├── CustomerRepository.java
├── OrderRepository.java
├── JdbcProductRepository.java     MySQL implementations of the interfaces
├── JdbcCustomerRepository.java
├── JdbcOrderRepository.java
│
├── database/
│   ├── 01_create_database_and_user.sql
│   ├── 02_schema.sql
│   └── 03_reset_data.sql          (optional: empties the tables)
├── lib/                       Put the MySQL driver jar here
├── db.properties.example      Template for your connection settings
├── build.bat / build.sh       Compile the project
└── run.bat / run.sh           Run a class, e.g. run.bat StoreAppDb
```

---

## 8. Database design

```
customers 1 ──< orders 1 ──< order_items >── 1 products
```

| Table | Holds | Key points |
|---|---|---|
| `customers` | id, name, email, phone | email is unique |
| `products` | id, name, category, base_price, weight_kg, stock, file_size_mb, billing_cycle | one table for all three categories; a CHECK constraint ensures each category fills the right columns |
| `orders` | id, customer, subtotal, discount, delivery type and fee, payment type and reference, status, total, time | status is PENDING, PAID, SHIPPED or DELIVERED |
| `order_items` | order, product, quantity, unit price, line total | unit price records the price at purchase time |

Money is stored as `DECIMAL(12,2)`, never as a floating-point number.

---

## 9. How the design works

This project demonstrates core object-oriented principles:

- **Inheritance and polymorphism:** `PhysicalProduct`, `DigitalProduct` and `SubscriptionProduct` extend `Product` and each price, ship and describe themselves differently.
- **Interfaces:** payment, delivery and discount rules are interfaces. `OrderService` depends only on those interfaces, so a new payment method needs no change to the checkout code (open/closed principle).
- **Composition:** a `Customer` has a `ShoppingCart`; an `Order` is built from a customer, items, a delivery method and a payment method.
- **Repository pattern:** `Catalogue`, `CustomerRegistry` and `OrderService` talk to repository **interfaces**. The JDBC classes implement them. Without a repository the classes work in memory exactly as before.
- **Transactions:** `JdbcOrderRepository.saveCheckout` saves the order, its items and the stock reduction in one transaction. If any step fails, nothing is saved. Stock is reduced with `UPDATE ... WHERE stock >= ?`, so two buyers cannot take the last item.
- **Security:** all SQL uses `PreparedStatement` (protects against SQL injection). Card numbers are validated but never stored. The app's database user can read and write rows but cannot create or drop tables.

To add a new payment method, create a class implementing `PaymentMethod`, then add one line for it in `JdbcOrderRepository.paymentCode` and `paymentName`, and add its code to the `payment_type` ENUM in the schema.

---

## 10. Troubleshooting

| Message | Cause | Fix |
|---|---|---|
| `Error: Could not find or load main class` (IntelliJ) | The run configuration has no main class | Delete it, then use the green arrow beside `main` in `StoreAppDb.java` |
| `No suitable driver found for jdbc:mysql...` | The MySQL jar is not on the classpath | Put the jar in `lib/` and add it in IntelliJ under Project Structure → Libraries |
| `No database settings found` | `db.properties` is missing or in the wrong folder | Copy `db.properties.example` to `db.properties` in the project folder; in IntelliJ set the working directory |
| `Access denied for user 'savanna_app'` | Password in `db.properties` differs from the one in script 01 | Make them identical; to change the MySQL password run `ALTER USER 'savanna_app'@'localhost' IDENTIFIED BY 'new_password';` as root |
| `Unknown database 'savanna_mart'` | Scripts 01 and 02 were not run | Run both in Workbench on a connected tab |
| `Communications link failure` or `Connection refused` | MySQL is not running | Windows: `Win + R`, `services.msc`, start **MySQL80** |
| Workbench lightning bolt is greyed out | The script tab says *unconnected* | Go to the Home tab, double-click your connection, and open the script in the new tab |
| `javac` is not recognized | Only a JRE is installed, or Java is not on PATH | Install a JDK and reopen the terminal |
| `Not enough stock` after several runs | Demo stock is limited | Run `database/03_reset_data.sql` |
| `Table ... doesn't exist` | Script 02 was not run | Run `database/02_schema.sql` |

---

## 11. Known limitations

- **Payments are simulated.** If saving an order failed after a real payment, a production system would need to issue a refund.
- **Prices in the Java code are `double`.** They are stored exactly in MySQL, but a full move to `BigDecimal` in the classes would be the next improvement.
- **One connection per operation.** This is simple and fine for learning. Connection pooling (for example HikariCP) would suit a real deployment.
- **No user interface beyond the console demo.** The domain and data layers are ready to sit behind a menu, a web layer or a GUI.
- **Stock in memory.** Several programs running at once would each cache stock; the database guard prevents overselling, but a screen may show stale numbers until restart.