# StockManager: how to run it

A stock management marketplace with 4 portals: **Buyer**, **Seller**, **Delivery partner** and **Admin**.
Built with Java 17, Servlets + JSP, JDBC and MySQL 8, and runs on Apache Tomcat 10.1.

---

## 1. What you need (one-time)

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 or newer | `java -version` should print 17+ |
| MySQL Server | 8.x | Use the MySQL 8 service. Don't also run XAMPP MySQL (both use port 3306). |
| Apache Tomcat | **10.1.x** | Tomcat 9 will NOT work (this app uses `jakarta.*`). Only needed for option B below. |
| Maven | not needed | The project ships with the Maven wrapper (`mvnw.cmd`). |

## 2. Create the database

1. Open **MySQL Workbench** and connect as `root`.
2. *File → Open SQL Script…* and choose **`database/setup.sql`**, then click the ⚡ *Execute* button.
   (Terminal alternative: `mysql -u root -p < database/setup.sql`)

This creates `stock_db` with all tables and demo data. It **wipes** existing StockManager tables.
If you already have data from the old `schema_v3.sql` + `seed_data.sql` that you want to keep, run
`database/upgrade_from_v3.sql` once instead.

## 3. Set your MySQL password

Open **`src/main/resources/db.properties`** and set `db.password` to your MySQL root password.
You don't need to change any Java code.

## 4. Build and run

Open a terminal (PowerShell or cmd) **in the project folder**, then choose one option.

### Option A: one command (Tomcat is downloaded automatically the first time)
```
mvnw.cmd clean package cargo:run
```
Wait for `Press Ctrl-C to stop the container...`, then open the site. Press Ctrl+C to stop it.

### Option B: your own Tomcat 10.1
```
mvnw.cmd clean package
```
1. Copy `target\stock-management.war` into `<tomcat>\webapps\`.
2. Start Tomcat with `<tomcat>\bin\startup.bat`.

### Open the app
**http://localhost:8080/stock-management/**

## 5. Demo logins

On the login page, click a name to fill it in.

| Role | Username | Password | Lands on |
|---|---|---|---|
| Admin | `admin` | `admin123` | Admin overview |
| Seller | `seller1` / `seller2` | `seller123` | Seller dashboard |
| Buyer | `buyer1` / `buyer2` | `buyer123` | Store |
| Delivery partner | `delivery1` / `delivery2` | `delivery123` | My deliveries |
| Delivery (not approved) | `delivery3` | `delivery123` | Blocked until the admin approves it |

## 6. Try the whole flow (about 5 minutes)

1. **buyer1**: add a few products to the cart → *Checkout* → enter an address → *Place order*.
2. **seller1** (and **seller2** if you bought their items): *Orders to send* → **Mark packed**.
   Once every seller has packed, the order becomes *Ready to ship*.
3. **admin**: *Dispatch* → choose a rider → **Assign**.
4. **delivery1**: *My deliveries* → **Accept** → **Picked up** → **Start delivery** → **Delivered**.
5. **buyer1**: open the order to see the full timeline. You can **request a return** (within 7 days).
6. **admin**: *Returns* → **Approve** → **Item received, refund**. The stock goes back to the seller.

Also try: a buyer cancelling before dispatch (the stock comes back), a rider declining a job or reporting
a failed delivery (the order returns to the dispatch queue), and approving `delivery3` in *Users*.

## 7. Troubleshooting

| Problem | Fix |
|---|---|
| Login says "Invalid username or password" for demo users | You ran the old `seed_data.sql`. Run `database/setup.sql` (or `upgrade_from_v3.sql`). |
| `Access denied for user 'root'` in the Tomcat log | Wrong password in `db.properties`. Fix it, rebuild and redeploy. |
| `Communications link failure` | MySQL service isn't running, or it isn't on port 3306. |
| 404 on `/stock-management/` | The WAR isn't deployed yet, or you're on Tomcat 9. Use 10.1. |
| "Security token missing or expired" | The page was open too long (session expired). Refresh and try again. |
| Port 8080 already in use | Stop the other Tomcat/XAMPP, or change the port in `server.xml` / `cargo.servlet.port`. |

## 8. Project layout

```
database/setup.sql               full schema + demo data (run this)
database/upgrade_from_v3.sql     upgrade an old database without losing data
src/main/resources/db.properties DB url / user / password
src/main/java/com/stockman/
    dao/        all SQL (OrderDAO, DeliveryDAO, ProductDAO, UserDAO, ReturnDAO, AuditDAO ...)
    servlets/   one controller per page (Catalog, Cart, Checkout, SellerOrders, Dispatch ...)
    filters/    EncodingFilter -> AuthFilter (login + role rules) -> CsrfFilter
    model/      plain Java objects
    util/       Web (escaping, money, flash), CSRFUtil, PasswordUtil (BCrypt) ...
src/main/webapp/
    index.jsp, error.jsp         public pages
    WEB-INF/layout/*.jspf        shared header / sidebar / footer
    WEB-INF/views/**.jsp         every other page (can't be opened directly)
```
