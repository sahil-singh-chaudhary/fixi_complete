-- FIXI sample reference data.
-- Preferred path: start the Spring Boot app once; DataSeeder inserts demo users,
-- categories, providers, products, and a completed enquiry+review when the DB is empty.
-- Passwords below are plaintext for documentation only. The app stores BCrypt hashes.
-- Do not insert '0000-00-00 00:00:00' into timestamp columns (MySQL NO_ZERO_DATE).
-- Omit created_at/updated_at columns to use DEFAULT CURRENT_TIMESTAMP(6), or set NOW(6).

USE fixi;

-- Demo accounts (created by DataSeeder):
-- admin@fixi.local / Admin@123
-- customer@fixi.local / Customer@123
-- rajesh.plumber@fixi.local / Provider@123   (APPROVED)
-- meena.electric@fixi.local / Provider@123   (APPROVED)
-- arjun.ac@fixi.local / Provider@123         (APPROVED, Gurugram)
-- priya.wood@fixi.local / Provider@123       (APPROVED, Noida)
-- pending.fix@fixi.local / Provider@123     (PENDING — not listed publicly)

-- Service categories seeded: Plumbing, Electrical, Appliance Repair, Carpentry,
-- Painting, Mobile Repair, Laptop/PC, Deep Cleaning (EN + HI labels).

-- Products seeded across Tools, Fittings & Parts, Consumables (8 SKUs with stock).

-- One COMPLETED enquiry + real 5★ review for Rajesh Reliable Plumbing.
-- One SUBMITTED enquiry for Meena Electrical Works.

-- To re-seed: DROP DATABASE fixi; CREATE DATABASE fixi ...; restart the app.
