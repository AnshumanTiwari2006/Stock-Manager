# Stock Management Application - Implementation Plan

This document outlines the implementation plan for a Stock Management Application. The system will be built using technologies typically taught at the college level (5th semester), ensuring it is simple, understandable, and free of complex frameworks.

## Goal Description

The goal is to develop a Stock Management System for Sellers, Clients, and Partners. The backend will use **Java Servlets and JSP (JavaServer Pages)** running on an **Apache Tomcat Server**. The frontend will use plain **HTML, CSS, and Vanilla JavaScript** (no Node.js, React, or complex frontend frameworks). The database will be **MySQL**, connected via standard **JDBC**.

## User Review Required

> [!IMPORTANT]
> Please review the proposed **Technology Stack** below. I have updated the plan to use core **Java (Servlets/JSP)** on **Tomcat** instead of Spring Boot, as it perfectly aligns with a 5th-semester engineering student's curriculum. I also removed Node.js entirely. 
> *Note on PHP: You mentioned PHP and Tomcat in the prompt. Typically, Tomcat is used for Java (JSP/Servlets), while PHP uses Apache HTTP Server (XAMPP/WAMP). I have selected JSP/Servlets to match your requirement for "Java things and Tomcat". Please let me know if you strictly need PHP instead.*

## Proposed Features

The application will include simple, straightforward features:

### Core Features
1. **User Authentication:** Simple login for Admin, Sellers, and Clients using session management.
2. **Dashboard:** A basic home page showing summary metrics (e.g., total products, total users).

### Seller Side (Inventory)
3. **Product Management:** CRUD (Create, Read, Update, Delete) operations for inventory items using HTML forms and Servlets.
4. **Category Management:** Basic categorization of products.
5. **Inventory Alerts:** Visual highlights for low-stock items.

### Client Side (Shopping)
6. **Product Catalog:** A page to view all available products.
7. **Shopping Cart:** Add products to a cart (stored in HTTP Session).
8. **Checkout:** Place an order which saves the details to the database.
9. **Order History:** View past orders.

## Proposed Technical Architecture

### 1. Database Layer (MySQL)
A standard relational schema. Key tables:
*   `users` (id, username, password, role)
*   `products` (id, name, price, stock_quantity, category)
*   `orders` (id, user_id, total_amount, status)
*   `order_items` (id, order_id, product_id, quantity)

### 2. Backend Layer (Java Servlets & JSP)
*   **Web Server:** Apache Tomcat.
*   **Servlets:** Handle business logic (e.g., `LoginServlet`, `AddProductServlet`, `CheckoutServlet`).
*   **JSP:** Presentation layer to display dynamic HTML using data passed from Servlets.
*   **JDBC:** Standard `java.sql.*` classes (Connection, PreparedStatement, ResultSet) to interact with MySQL.

### 3. Frontend Layer
*   **HTML/CSS:** Basic semantic HTML with vanilla CSS (or a simple library like Bootstrap) for styling.
*   **JavaScript:** Vanilla JS for basic client-side form validation (no Node.js or npm).

## Verification Plan

### Manual Verification
*   Deploy the application to a local Tomcat server.
*   Verify that users can register, login, add products, and place orders through the browser.
*   Check the MySQL database to ensure data is correctly inserted and updated.
