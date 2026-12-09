CREATE TABLE orders (
  id BINARY(16) NOT NULL PRIMARY KEY,
  user_id BINARY(16) NOT NULL,
  status VARCHAR(20) NOT NULL,
  observations VARCHAR(500) NULL,
  total DECIMAL(12,2) NOT NULL,
  version INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  deleted_at DATETIME NULL,
  INDEX idx_orders_user_created (user_id, created_at),
  INDEX idx_orders_status (status)
);

CREATE TABLE order_items (
  id BINARY(16) NOT NULL PRIMARY KEY,
  order_id BINARY(16) NOT NULL,
  product_id BINARY(16) NOT NULL,
  product_name VARCHAR(150) NOT NULL,
  product_sku VARCHAR(50) NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  quantity INT NOT NULL,
  subtotal DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id),
  CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
  INDEX idx_order_items_product (product_id)
);
