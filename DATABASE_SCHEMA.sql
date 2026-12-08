-- FIXI MySQL schema (reference). Spring JPA also creates/updates tables via ddl-auto=update.
-- SAFE TIMESTAMP DEFAULTS: use CURRENT_TIMESTAMP(6), never zero dates (NO_ZERO_DATE).
-- Charset: utf8mb4

CREATE DATABASE IF NOT EXISTS fixi CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fixi;

CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(180) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  phone VARCHAR(20),
  role VARCHAR(20) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  INDEX idx_users_role (role)
);

CREATE TABLE customers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL UNIQUE,
  address_line VARCHAR(255),
  city VARCHAR(100),
  pin_code VARCHAR(12),
  latitude DOUBLE,
  longitude DOUBLE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE providers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL UNIQUE,
  business_name VARCHAR(160) NOT NULL,
  bio VARCHAR(1000),
  city VARCHAR(100),
  pin_code VARCHAR(12),
  address_line VARCHAR(255),
  latitude DOUBLE,
  longitude DOUBLE,
  experience_years VARCHAR(40),
  starting_price DECIMAL(10,2),
  verification_status VARCHAR(20) NOT NULL,
  available_now BOOLEAN NOT NULL DEFAULT TRUE,
  service_area_note VARCHAR(500),
  profile_photo_path VARCHAR(255),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_providers_user FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_providers_status (verification_status),
  INDEX idx_providers_city (city)
);

CREATE TABLE service_categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  slug VARCHAR(80) NOT NULL UNIQUE,
  name_en VARCHAR(120) NOT NULL,
  name_hi VARCHAR(120) NOT NULL,
  description_en VARCHAR(255),
  description_hi VARCHAR(255),
  icon_key VARCHAR(80),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  sort_order INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE provider_services (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  provider_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  base_price DECIMAL(10,2),
  notes VARCHAR(500),
  primary_service BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_ps_provider FOREIGN KEY (provider_id) REFERENCES providers(id),
  CONSTRAINT fk_ps_category FOREIGN KEY (category_id) REFERENCES service_categories(id),
  UNIQUE KEY uk_provider_category (provider_id, category_id)
);

CREATE TABLE provider_availability (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  provider_id BIGINT NOT NULL,
  day_of_week INT NOT NULL,
  start_time VARCHAR(8) NOT NULL,
  end_time VARCHAR(8) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT fk_pa_provider FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE provider_verifications (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  provider_id BIGINT NOT NULL,
  document_type VARCHAR(80),
  document_path VARCHAR(255),
  document_number VARCHAR(80),
  status VARCHAR(20) NOT NULL,
  admin_notes VARCHAR(500),
  reviewed_by_admin_id BIGINT,
  reviewed_at TIMESTAMP(6) NULL DEFAULT NULL,
  submitted_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_pv_provider FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE service_enquiries (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  provider_id BIGINT NOT NULL,
  category_id BIGINT,
  title VARCHAR(160) NOT NULL,
  description VARCHAR(2000) NOT NULL,
  preferred_time_note VARCHAR(255),
  location_note VARCHAR(255),
  status VARCHAR(30) NOT NULL,
  provider_response VARCHAR(1000),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_se_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
  CONSTRAINT fk_se_provider FOREIGN KEY (provider_id) REFERENCES providers(id),
  CONSTRAINT fk_se_category FOREIGN KEY (category_id) REFERENCES service_categories(id),
  INDEX idx_enquiry_status (status)
);

CREATE TABLE enquiry_audio (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL,
  file_path VARCHAR(255) NOT NULL,
  content_type VARCHAR(80),
  duration_ms BIGINT,
  file_size_bytes BIGINT,
  uploaded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_ea_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id)
);

CREATE TABLE enquiry_images (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL,
  file_path VARCHAR(255) NOT NULL,
  content_type VARCHAR(80),
  file_size_bytes BIGINT,
  caption VARCHAR(255),
  uploaded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_ei_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id)
);

CREATE TABLE enquiry_status_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL,
  from_status VARCHAR(30) NOT NULL,
  to_status VARCHAR(30) NOT NULL,
  note VARCHAR(500),
  changed_by_user_id BIGINT,
  changed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_esh_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id)
);

CREATE TABLE reviews (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL UNIQUE,
  customer_id BIGINT NOT NULL,
  provider_id BIGINT NOT NULL,
  rating INT NOT NULL,
  comment VARCHAR(1000),
  visible BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_rev_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id),
  CONSTRAINT fk_rev_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
  CONSTRAINT fk_rev_provider FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE favourites (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  provider_id BIGINT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  UNIQUE KEY uk_fav_customer_provider (customer_id, provider_id),
  CONSTRAINT fk_fav_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
  CONSTRAINT fk_fav_provider FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE contact_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  provider_id BIGINT NOT NULL,
  contact_type VARCHAR(40) NOT NULL,
  contacted_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_ch_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
  CONSTRAINT fk_ch_provider FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE product_categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  slug VARCHAR(80) NOT NULL UNIQUE,
  name_en VARCHAR(120) NOT NULL,
  name_hi VARCHAR(120) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  sort_order INT NOT NULL DEFAULT 0
);

CREATE TABLE products (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name_en VARCHAR(160) NOT NULL,
  name_hi VARCHAR(160) NOT NULL,
  description_en VARCHAR(1000),
  description_hi VARCHAR(1000),
  price DECIMAL(10,2) NOT NULL,
  stock_qty INT NOT NULL,
  unit_label VARCHAR(80),
  image_path VARCHAR(255),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_prod_cat FOREIGN KEY (category_id) REFERENCES product_categories(id)
);

CREATE TABLE cart_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  added_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  UNIQUE KEY uk_cart_customer_product (customer_id, product_id),
  CONSTRAINT fk_cart_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
  CONSTRAINT fk_cart_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE orders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  order_number VARCHAR(40) NOT NULL UNIQUE,
  status VARCHAR(20) NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  shipping_address VARCHAR(255),
  city VARCHAR(100),
  pin_code VARCHAR(12),
  demo_payment BOOLEAN NOT NULL DEFAULT TRUE,
  payment_label VARCHAR(80),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(id)
);

CREATE TABLE order_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  unit_price DECIMAL(10,2) NOT NULL,
  line_total DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_oi_order FOREIGN KEY (order_id) REFERENCES orders(id),
  CONSTRAINT fk_oi_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE material_suggestions (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL,
  product_id BIGINT,
  material_name VARCHAR(160) NOT NULL,
  quantity_suggested INT NOT NULL DEFAULT 1,
  notes VARCHAR(500),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_ms_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id),
  CONSTRAINT fk_ms_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE repair_estimates (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enquiry_id BIGINT NOT NULL,
  labour_cost DECIMAL(12,2) NOT NULL,
  materials_cost DECIMAL(12,2),
  total_cost DECIMAL(12,2) NOT NULL,
  notes VARCHAR(1000),
  estimated_hours INT,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_re_enquiry FOREIGN KEY (enquiry_id) REFERENCES service_enquiries(id)
);

CREATE TABLE notifications (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(160) NOT NULL,
  message VARCHAR(500) NOT NULL,
  type VARCHAR(40),
  read_flag BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE reports (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  reporter_user_id BIGINT NOT NULL,
  target_user_id BIGINT,
  target_provider_id BIGINT,
  target_enquiry_id BIGINT,
  target_review_id BIGINT,
  reason VARCHAR(80) NOT NULL,
  details VARCHAR(1000),
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_rep_user FOREIGN KEY (reporter_user_id) REFERENCES users(id)
);
