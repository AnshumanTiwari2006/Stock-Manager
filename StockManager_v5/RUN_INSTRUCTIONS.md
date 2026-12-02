# StockManager: how to run it

A stock management marketplace with 4 portals (**Buyer**, **Seller**, **Delivery partner**, **Admin**),
a **live order journey** view, and an **end-to-end simulator**.
Built with Java 17, Servlets + JSP, JDBC and **SQLite**: the whole database is one file, with no MySQL needed.
It runs on Apache Tomcat 10.1.

---

## 1. What you need (one-time)

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 or newer | e.g. Eclipse Temurin 17/21. Tick **"Set JAVA_HOME"** in the installer. |
| Apache Tomcat | **10.1.x** | Download the "64-bit Windows zip" from tomcat.apache.org and unzip it, e.g. to `C:\apache-tomcat-10.1.34`. Tomcat 9 will NOT work. |

That's all. There's no MySQL and no Maven. The SQLite driver and BCrypt are already in the `lib` folder.

## 2. Run it: double-click `deploy.bat`

`deploy.bat` does everything:
1. finds Tomcat and the JDK
2. stops Tomcat if it's running
3. compiles the Java code
4. copies pages, styles, libraries and settings into `Tomcat\webapps\stock-management`
5. starts Tomcat and opens **http://localhost:8080/stock-management/** in your browser

If Tomcat isn't found automatically, it asks for the folder. You can also set it once at the top of
`deploy.bat`: `set "TOMCAT_HOME=C:\apache-tomcat-10.1.34"`.

Run `deploy.bat` again after any code change.
`deploy.bat nostart` only builds and copies, without starting Tomcat.

## 3. The database (SQLite)

* The file is **`database\stockmanager.db`** inside this project folder.
* It is **created automatically** with all tables and demo data the first time the app starts.
* It is kept when you redeploy. Your orders are not lost.
* To look inside it, open it with **DB Browser for SQLite** (free).
* **Reset to demo data:** stop Tomcat (`Tomcat\bin\shutdown.bat`), delete `database\stockmanager.db`
  (plus any `-wal` / `-shm` files next to it), and run `deploy.bat`.
* The table definitions and demo data are in `src\main\resources\db\schema.sql` and `seed.sql`.

## 4. Demo logins

On the login page, click a name to fill it in.

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Seller | `seller1` / `seller2` | `seller123` |
| Buyer | `buyer1` / `buyer2` | `buyer123` |
| Delivery partner | `delivery1` / `delivery2` | `delivery123` |
| Delivery (not approved yet) | `delivery3` | `delivery123` |

## 5. See everything end to end

### The simulator (admin)
Log in as **admin**, then go to **Simulator**. Pick a buyer and products (one discounted product from each of
two sellers is pre-ticked), then click **Place order & start simulation**. The order then plays through every stage
for real:

> seller listing & discount → buyer orders → each seller packs → admin assigns a rider →
> rider accepts → rider picks up → out for delivery (the rider moves along the route) → delivered, cash collected

At every step, four panels show what the **Buyer, Seller, Admin and Rider portals** display right now,
and highlight whose turn it is. Use Pause / Next step / Speed to control it. To watch the other portals change
live, open them in a second browser or a private window.

### Live journey (everyone)
* **Live journey board** (sidebar) lists your orders with a progress bar.
* **Live journey** / **Track** / **Journey** buttons appear on order pages, *My orders*, *Orders to send* and
  the rider's job cards. The page refreshes itself every few seconds.

### Seller discounts
Sellers set a discount (0-90 %) in **My inventory**, either in the product form or in the Discount column.
Buyers see the old price crossed out and a "-20%" tag. Orders store both the list price and the discount.

## 6. Try the manual flow

1. **buyer1**: add products → *Checkout* → *Place order*.
2. **seller1 / seller2**: *Orders to send* → **Mark packed**.
3. **admin**: *Dispatch* → choose a rider → **Assign**.
4. **delivery1**: *My deliveries* → **Accept** → **Picked up** → **Start delivery** → **Delivered**.
5. **buyer1**: open the order and **Request return**. **admin**: *Returns* → Approve → Refund.

## 7. Troubleshooting

| Problem | Fix |
|---|---|
| `javac was not found` | Install a JDK (not just a JRE) and open a new terminal. |
| "does not look like a Tomcat folder" | Set `TOMCAT_HOME` at the top of `deploy.bat`. |
| "Could not remove the old webapps folder" | Tomcat is still running. Close its window, or run `Tomcat\bin\shutdown.bat`, then retry. |
| Tomcat runs as a Windows service | Right-click `deploy.bat` → *Run as administrator* so it can stop and start the service. |
| Page says 404 | Wait a few seconds after starting and refresh. Check `Tomcat\logs\catalina.*.log`. |
| "Security token missing or expired" | The page was open too long. Refresh and try again. |
| Port 8080 already in use | Stop the other server, or change the port in `Tomcat\conf\server.xml`. |

Maven users can still run `mvnw.cmd clean package` (the `pom.xml` uses sqlite-jdbc instead of MySQL).

## 8. Project layout

```
deploy.bat                         build + copy to Tomcat + start (double-click)
database\stockmanager.db           the SQLite database (created automatically)
lib\                               sqlite-jdbc + jbcrypt jars (copied into the app by deploy.bat)
src\main\resources\db\schema.sql   table definitions      seed.sql  demo data
src\main\resources\db.properties   database file location (deploy.bat fills it in)
src\main\java\com\stockman\
    dao\        all SQL: OrderDAO, DeliveryDAO, ProductDAO, ReturnDAO, JourneyService (journey + simulator) ...
    servlets\   one controller per page: Catalog, Cart, Checkout, SellerOrders, Dispatch, Journey, Simulator ...
    filters\    EncodingFilter -> AuthFilter (login + role rules) -> CsrfFilter
src\main\webapp\
    js\journey.js                  draws the live journey (used by journey + simulator pages)
    WEB-INF\views\**.jsp           every page (can't be opened directly)
```
