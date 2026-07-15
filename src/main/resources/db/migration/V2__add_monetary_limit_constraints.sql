ALTER TABLE products
    ADD CONSTRAINT ck_products_price_max
        CHECK (price <= 999999999999.99);

ALTER TABLE customer_orders
    ADD CONSTRAINT ck_customer_orders_total_max
        CHECK (total <= 99999999999999000.00);

ALTER TABLE order_items
    ADD CONSTRAINT ck_order_items_quantity_max
        CHECK (quantity <= 1000),
    ADD CONSTRAINT ck_order_items_unit_price_max
        CHECK (unit_price <= 999999999999.99),
    ADD CONSTRAINT ck_order_items_subtotal_max
        CHECK (subtotal <= 999999999999990.00);
