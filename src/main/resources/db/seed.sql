-- StockManager demo data (SQLite). Loaded automatically into a brand-new database.

-- =============================================================
-- DEMO USERS  (real BCrypt hashes, cost 10)
-- =============================================================
INSERT INTO users (username, password_hash, email, full_name, phone, role, address_line1, city, state, pincode, is_active) VALUES
('admin',     '$2a$10$H.aS7piRm9tFoiKG5Ia7Le.qP08Y2udnJ2DyNt6cPIVrHQY0DCvKO',    'admin@stockmanager.in',     'System Administrator', '9000000001', 'admin',            'Head Office, Nariman Point',        'Mumbai',    'Maharashtra', '400021', 1),
('seller1',   '$2a$10$fodYfLYLBEeIuJZ8T7uLteyA2JdPatbcsWk6jr2aDTyFEefEmhL1S',   'seller1@stockmanager.in',   'Raj Electronics',      '9000000002', 'seller',           'Shop 12, Nehru Place',              'New Delhi', 'Delhi',       '110019', 1),
('seller2',   '$2a$10$fodYfLYLBEeIuJZ8T7uLteyA2JdPatbcsWk6jr2aDTyFEefEmhL1S',   'seller2@stockmanager.in',   'Priya Fashion House',  '9000000003', 'seller',           '88 Commercial Street',              'Bangalore', 'Karnataka',   '560001', 1),
('buyer1',    '$2a$10$iZg9P8dOBV/R/jC247FLVOuC0xG4gEm0Y1/I2RGcYCHXXJxZykaxm',    'buyer1@email.com',          'Aditya Sharma',        '9000000004', 'client',           '42 MG Road, Koregaon Park',         'Pune',      'Maharashtra', '411001', 1),
('buyer2',    '$2a$10$iZg9P8dOBV/R/jC247FLVOuC0xG4gEm0Y1/I2RGcYCHXXJxZykaxm',    'buyer2@email.com',          'Sneha Patel',          '9000000005', 'client',           '15 CG Road, Navrangpura',           'Ahmedabad', 'Gujarat',     '380009', 1),
('delivery1', '$2a$10$XsE8Vf6d2AKh9K4GffYRT.wemyEABZq7PsOJPu4ZHVvCsZ04awnmG', 'delivery1@stockmanager.in', 'Vikram Singh',         '9000000006', 'delivery_partner', NULL,                                'Pune',      'Maharashtra', '411001', 1),
('delivery2', '$2a$10$XsE8Vf6d2AKh9K4GffYRT.wemyEABZq7PsOJPu4ZHVvCsZ04awnmG', 'delivery2@stockmanager.in', 'Ankit Kumar',          '9000000007', 'delivery_partner', NULL,                                'Ahmedabad', 'Gujarat',     '380001', 1),
('delivery3', '$2a$10$XsE8Vf6d2AKh9K4GffYRT.wemyEABZq7PsOJPu4ZHVvCsZ04awnmG', 'delivery3@stockmanager.in', 'Rohan Mehta',          '9000000008', 'delivery_partner', NULL,                                'Mumbai',    'Maharashtra', '400001', 0);


-- =============================================================
-- CATEGORIES
-- =============================================================
INSERT INTO categories (name, slug, description, display_order) VALUES
('Electronics',  'electronics',  'Phones, laptops, accessories and gadgets',         1),
('Clothing',     'clothing',     'Apparel, footwear and fashion accessories',         2),
('Books',        'books',        'Fiction, non-fiction, academic and reference',       3),
('Kitchen',      'kitchen',      'Cookware, appliances and dining essentials',         4),
('Stationery',   'stationery',   'Office supplies, writing instruments and paper',     5),
('Sports',       'sports',       'Fitness equipment, sportswear and outdoor gear',     6),
('Home Decor',   'home-decor',   'Furniture, lighting and decorative accessories',     7),
('Health',       'health',       'Personal care, vitamins and wellness products',      8);


-- =============================================================
-- PRODUCTS (assigned to seller1 and seller2)
-- =============================================================
INSERT INTO products (name, sku, description, price, stock_quantity, category_id, seller_id, weight_grams) VALUES
-- Electronics (seller1)
('Wireless Bluetooth Headphones',    'EL-WBH-001', 'Premium over-ear headphones with active noise cancellation. 30-hour battery life.',  2499.00, 45, 1, 2, 250),
('USB-C Fast Charging Cable 1m',     'EL-UFC-002', 'Braided nylon USB-C cable with 65W fast charging support.',                          349.00, 200, 1, 2, 35),
('Portable Power Bank 10000mAh',     'EL-PPB-003', 'Slim power bank with dual USB output and LED indicator.',                            1299.00, 80, 1, 2, 220),
('Mechanical Keyboard RGB',          'EL-MKR-004', 'Full-size mechanical keyboard with Cherry MX switches and RGB backlight.',            3999.00, 25, 1, 2, 850),
('Wireless Mouse Ergonomic',         'EL-WME-005', 'Ergonomic vertical mouse with adjustable DPI. Reduces wrist strain.',                899.00, 60, 1, 2, 120),
('Webcam HD 1080p',                  'EL-WHD-006', 'Full HD webcam with built-in microphone and auto-focus.',                             1799.00, 35, 1, 2, 150),
('Smart LED Desk Lamp',              'EL-SDL-007', 'Touch-controlled desk lamp with 5 brightness levels and USB charging port.',          1499.00, 40, 1, 2, 600),

-- Clothing (seller2)
('Cotton Crew Neck T-Shirt',         'CL-CCT-001', 'Premium 100% cotton t-shirt. Available in multiple colours. Regular fit.',            599.00, 150, 2, 3, 180),
('Slim Fit Chino Trousers',          'CL-SFC-002', 'Stretch cotton chinos with modern slim fit. Machine washable.',                       1299.00, 75, 2, 3, 350),
('Hooded Zip Sweatshirt',            'CL-HZS-003', 'Fleece-lined hoodie with front zip and kangaroo pockets.',                            1799.00, 50, 2, 3, 450),
('Running Shoes Lightweight',        'CL-RSL-004', 'Breathable mesh upper with EVA midsole. Great for daily runs.',                       2499.00, 30, 2, 3, 280),

-- Books (seller1)
('Clean Code by Robert C. Martin',   'BK-CCD-001', 'A handbook of agile software craftsmanship. Essential for every developer.',          450.00, 100, 3, 2, 520),
('Design Patterns GoF',              'BK-DPG-002', 'Elements of Reusable Object-Oriented Software by the Gang of Four.',                  650.00, 60, 3, 2, 680),
('The Pragmatic Programmer',         'BK-TPP-003', 'Your journey to mastery. 20th anniversary edition.',                                  550.00, 80, 3, 2, 480),

-- Kitchen (seller2)
('Stainless Steel Water Bottle 1L',  'KT-SSW-001', 'Double-wall vacuum insulated. Keeps drinks hot 12h, cold 24h.',                      799.00, 90, 4, 3, 350),
('Non-Stick Frying Pan 26cm',        'KT-NFP-002', 'PFOA-free ceramic coating. Suitable for all hob types including induction.',          1199.00, 45, 4, 3, 750),
('Electric Kettle 1.5L',             'KT-EKT-003', 'Rapid boil kettle with auto shut-off and boil-dry protection.',                       899.00, 55, 4, 3, 800),

-- Stationery (seller1)
('Premium Notebook A5 Ruled',        'ST-PNA-001', '200-page acid-free paper. Lay-flat binding with ribbon bookmark.',                    299.00, 120, 5, 2, 280),
('Gel Pen Set 10-Pack',              'ST-GPS-002', 'Fine tip 0.5mm gel pens in assorted colours. Quick-drying ink.',                      199.00, 200, 5, 2, 100),
('Desk Organizer Bamboo',            'ST-DOB-003', 'Multi-compartment bamboo organizer for pens, cards and accessories.',                  699.00, 40, 5, 2, 450),

-- Sports (seller2)
('Yoga Mat 6mm Premium',             'SP-YMP-001', 'Non-slip TPE mat with alignment markers. Includes carry strap.',                      999.00, 35, 6, 3, 900),
('Resistance Bands Set (5)',         'SP-RBS-002', 'Latex-free resistance bands with 5 tension levels. Includes door anchor.',             599.00, 70, 6, 3, 200),
('Skipping Rope Adjustable',         'SP-SRA-003', 'Ball-bearing jump rope with foam handles. Adjustable length up to 3m.',               349.00, 85, 6, 3, 180);


-- =============================================================
-- WAREHOUSES
-- =============================================================
INSERT INTO warehouses (name, address, city, state, pincode, manager_id) VALUES
('Mumbai Central Warehouse',  'Plot 14, MIDC Industrial Area, Andheri East', 'Mumbai',    'Maharashtra', '400093', 1),
('Delhi Distribution Centre', 'Sector 18, Logistics Hub, Noida',             'New Delhi', 'Delhi',       '201301', 1);


-- =============================================================
-- DELIVERY ZONES
-- =============================================================
INSERT INTO delivery_zones (zone_name, city, state, pincode_prefix) VALUES
('Mumbai West',     'Mumbai',    'Maharashtra', '4000'),
('Mumbai East',     'Mumbai',    'Maharashtra', '4001'),
('Pune Metro',      'Pune',      'Maharashtra', '4110'),
('Delhi Central',   'New Delhi', 'Delhi',       '1100'),
('Delhi South',     'New Delhi', 'Delhi',       '1101'),
('Bangalore North', 'Bangalore', 'Karnataka',   '5600');


-- =============================================================
-- DELIVERY PARTNER ZONE ASSIGNMENTS
-- =============================================================
INSERT INTO delivery_partner_zones (partner_id, zone_id) VALUES
(6, 1), (6, 2), (6, 3),
(7, 4), (7, 5);


-- =============================================================
-- SAMPLE ORDERS
-- =============================================================
INSERT INTO orders (user_id, total_amount, status, shipping_name, shipping_phone, shipping_address, payment_method, payment_status, delivery_partner_id, order_date) VALUES
(4, 3148.00, 'delivered',       'Aditya Sharma', '9000000004', '42 MG Road, Koregaon Park, Pune, Maharashtra - 411001',      'cod',  'paid', 6, '2026-10-01 10:30:00'),
(4, 1299.00, 'out_for_delivery',      'Aditya Sharma', '9000000004', '42 MG Road, Koregaon Park, Pune, Maharashtra - 411001',      'cod',  'pending', 6, '2026-10-04 14:20:00'),
(5, 2499.00, 'processing',      'Sneha Patel',   '9000000005', '15 CG Road, Navrangpura, Ahmedabad, Gujarat - 380009',   'cod',  'pending', NULL, '2026-10-05 09:00:00'),
(5,  996.00, 'pending',         'Sneha Patel',   '9000000005', '15 CG Road, Navrangpura, Ahmedabad, Gujarat - 380009',   'cod',  'pending', NULL, '2026-10-06 08:15:00');


-- =============================================================
-- SAMPLE ORDER ITEMS
-- =============================================================
-- Order 1: Headphones + USB Cable
INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal) VALUES
(1, 1, 1, 2499.00, 2499.00),
(1, 2, 1,  349.00,  349.00),
(1, 18, 1, 299.00,  299.00);

-- Order 2: Chinos
INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal) VALUES
(2, 9, 1, 1299.00, 1299.00);

-- Order 3: Running Shoes
INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal) VALUES
(3, 11, 1, 2499.00, 2499.00);

-- Order 4: Gel Pens x2 + Notebook x2
INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal) VALUES
(4, 19, 2, 199.00, 398.00),
(4, 18, 2, 299.00, 598.00);


-- Orders 1-3 are already packed by their sellers; order 4 is waiting for seller1.


-- =============================================================
-- ORDER STATUS HISTORY
-- =============================================================
INSERT INTO order_status_history (order_id, old_status, new_status, changed_by, remarks) VALUES
(1, NULL,          'pending',    4, 'Order placed'),
(1, 'pending',     'confirmed',  1, 'Payment verified'),
(1, 'confirmed',   'processing', 2, 'Packing order'),
(1, 'processing',  'assigned',   1, 'Assigned to delivery partner'),
(1, 'assigned',    'picked_up',  6, 'Package collected'),
(1, 'picked_up',   'out_for_delivery', 6, 'Out for delivery'),
(1, 'out_for_delivery', 'delivered', 6, 'Delivered to customer'),
(2, NULL,          'pending',    4, 'Order placed'),
(2, 'pending',     'confirmed',  1, 'Confirmed'),
(2, 'confirmed',   'processing', 3, 'Packing'),
(2, 'processing',  'assigned',   1, 'Assigned'),
(2, 'assigned',    'picked_up',  6, 'Package collected'),
(2, 'picked_up',   'out_for_delivery', 6, 'Out for delivery'),
(3, NULL,          'pending',    5, 'Order placed'),
(3, 'pending',     'processing', 3, 'All items packed - ready to ship'),
(4, NULL,          'pending',    5, 'Order placed');


-- =============================================================
-- DELIVERY ASSIGNMENTS
-- =============================================================
INSERT INTO delivery_assignments (order_id, partner_id, assigned_at, status, accepted_at, picked_up_at, delivered_at) VALUES
(1, 6, '2026-10-01 10:45:00', 'delivered', '2026-10-01 11:00:00', '2026-10-01 14:00:00', '2026-10-02 10:30:00'),
(2, 6, '2026-10-04 14:45:00', 'in_transit', '2026-10-04 15:00:00', '2026-10-05 09:00:00', NULL);


-- =============================================================
-- SAMPLE NOTIFICATIONS
-- =============================================================
INSERT INTO notifications (user_id, title, message, type, link) VALUES
(4, 'Order Delivered',         'Your order #1 has been delivered successfully.',           'success', 'order?id=1'),
(4, 'Order Shipped',           'Your order #2 is on its way.',                             'info',    'order?id=2'),
(6, 'New Delivery Assignment', 'You have a new delivery assignment for order #2.',         'info',    'delivery-dashboard'),
(2, 'Low Stock Alert',         'USB-C Fast Charging Cable stock is running low (35 left).','warning', 'products');


-- =============================================================
-- APP SETTINGS
-- =============================================================
INSERT INTO app_settings (setting_key, setting_value) VALUES
('site_name',           'StockManager Pro'),
('currency_symbol',     'Rs.'),
('low_stock_threshold', '10'),
('max_cart_items',      '50'),
('delivery_fee',        '0.00'),
('cod_enabled',         'true');

-- =============================================================
-- Seller discounts (shown with a strike-through price in the store)
-- =============================================================
UPDATE products SET discount_percent = 20 WHERE sku IN ('EL-WBH-001','CL-HZS-003');
UPDATE products SET discount_percent = 10 WHERE sku IN ('EL-MKR-004','KT-SSW-001','BK-CCD-001');
UPDATE products SET discount_percent = 35 WHERE sku = 'SP-YMP-001';
UPDATE order_items SET list_price = unit_price;

-- =============================================================
-- Make the demo dates recent (so charts and the 7-day return window work today)
-- =============================================================
UPDATE orders SET order_date = datetime('now','localtime','-6 day') WHERE id = 1;
UPDATE orders SET order_date = datetime('now','localtime','-3 day') WHERE id = 2;
UPDATE orders SET order_date = datetime('now','localtime','-2 day') WHERE id = 3;
UPDATE orders SET order_date = datetime('now','localtime','-20 hour') WHERE id = 4;
UPDATE order_status_history
   SET changed_at = datetime((SELECT order_date FROM orders WHERE orders.id = order_status_history.order_id), '+' || (id * 2) || ' hour');
UPDATE orders SET actual_delivery = datetime(order_date, '+14 hour') WHERE id = 1;
UPDATE order_items SET packed_at = datetime((SELECT order_date FROM orders WHERE orders.id = order_items.order_id), '+3 hour')
 WHERE order_id IN (1, 2, 3);
UPDATE delivery_assignments
   SET assigned_at  = datetime((SELECT order_date FROM orders WHERE orders.id = delivery_assignments.order_id), '+5 hour'),
       accepted_at  = datetime((SELECT order_date FROM orders WHERE orders.id = delivery_assignments.order_id), '+6 hour'),
       picked_up_at = datetime((SELECT order_date FROM orders WHERE orders.id = delivery_assignments.order_id), '+8 hour'),
       delivered_at = CASE WHEN status = 'delivered'
                      THEN datetime((SELECT order_date FROM orders WHERE orders.id = delivery_assignments.order_id), '+14 hour') END;
UPDATE orders SET tracking_number    = 'SM' || substr(strftime('%Y%m%d', order_date), 3) || printf('%05d', id),
                  estimated_delivery = datetime(order_date, 'start of day', '+5 day');
UPDATE users SET created_at = datetime('now','localtime','-30 day');
