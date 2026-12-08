package com.fixi.config;

import com.fixi.entity.*;
import com.fixi.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(UserRepository userRepository,
                               CustomerRepository customerRepository,
                               ProviderRepository providerRepository,
                               ServiceCategoryRepository categoryRepository,
                               ProviderServiceRepository providerServiceRepository,
                               ProviderAvailabilityRepository availabilityRepository,
                               ProductCategoryRepository productCategoryRepository,
                               ProductRepository productRepository,
                               ReviewRepository reviewRepository,
                               ServiceEnquiryRepository enquiryRepository,
                               EnquiryStatusHistoryRepository historyRepository,
                               PasswordEncoder passwordEncoder,
                               PlatformTransactionManager transactionManager,
                               EntityManager entityManager) {
        return args -> {
            if (userRepository.count() == 0) {

            User admin = user("admin@fixi.local", "Admin@123", "FIXI Admin", "9999999999", Role.ADMIN, passwordEncoder);
            userRepository.save(admin);

            User custUser = user("customer@fixi.local", "Customer@123", "Ananya Sharma", "9810011100", Role.CUSTOMER, passwordEncoder);
            userRepository.save(custUser);
            Customer customer = new Customer();
            customer.setUser(custUser);
            customer.setCity("New Delhi");
            customer.setPinCode("110016");
            customer.setAddressLine("Hauz Khas Village");
            customer.setLatitude(28.5494);
            customer.setLongitude(77.2001);
            customerRepository.save(customer);

            ServiceCategory plumbing = cat("plumbing", "Plumbing", "प्लंबिंग", "Leaks, taps, pipes, water tanks", "रिसाव, नल, पाइप", "wrench", 1);
            ServiceCategory electrical = cat("electrical", "Electrical", "इलेक्ट्रिकल", "Wiring, switches, fans, inverters", "वायरिंग, स्विच, पंखे", "bolt", 2);
            ServiceCategory appliance = cat("appliance", "Appliance Repair", "उपकरण मरम्मत", "AC, fridge, washing machine, microwave", "एसी, फ्रिज, वॉशिंग मशीन", "appliance", 3);
            ServiceCategory carpentry = cat("carpentry", "Carpentry", "बढ़ईगीरी", "Furniture, doors, shelves", "फर्नीचर, दरवाजे", "hammer", 4);
            ServiceCategory painting = cat("painting", "Painting", "पेंटिंग", "Wall painting, touch-ups", "दीवार पेंटिंग", "paint", 5);
            ServiceCategory mobile = cat("mobile-repair", "Mobile Repair", "मोबाइल मरम्मत", "Screen, battery, charging port", "स्क्रीन, बैटरी", "phone", 6);
            ServiceCategory laptop = cat("laptop-repair", "Laptop / PC", "लैपटॉप / पीसी", "Hardware, OS, upgrades", "हार्डवेयर, ओएस", "laptop", 7);
            ServiceCategory cleaning = cat("cleaning", "Deep Cleaning", "डीप क्लीनिंग", "Home and kitchen deep clean", "घर और रसोई सफाई", "sparkle", 8, false);
            ServiceCategory maid = cat("maid", "Maid / Housekeeping", "मेड / हाउसकीपिंग", "Home help and housekeeping", "घर की मदद", "sparkle", 9, false);
            ServiceCategory housekeeping = cat("housekeeping", "Housekeeping", "हाउसकीपिंग", "Routine home upkeep", "नियमित सफाई", "sparkle", 10, false);
            categoryRepository.saveAll(List.of(plumbing, electrical, appliance, carpentry, painting, mobile, laptop, cleaning, maid, housekeeping));

            Provider p1 = provider(userRepository, passwordEncoder, "rajesh.plumber@fixi.local", "Provider@123",
                    "Rajesh Kumar", "9811122233", "Rajesh Reliable Plumbing",
                    "Licensed plumber with 12 years experience across South Delhi.",
                    "New Delhi", "110016", "Green Park", 28.5590, 77.2060, "12", new BigDecimal("299"), VerificationStatus.APPROVED);
            Provider p2 = provider(userRepository, passwordEncoder, "meena.electric@fixi.local", "Provider@123",
                    "Meena Verma", "9811133344", "Meena Electrical Works",
                    "Safe electrical repairs and installations. Verified credentials.",
                    "New Delhi", "110017", "Saket", 28.5244, 77.2066, "8", new BigDecimal("349"), VerificationStatus.APPROVED);
            Provider p3 = provider(userRepository, passwordEncoder, "arjun.ac@fixi.local", "Provider@123",
                    "Arjun Singh", "9811144455", "CoolAir Appliance Care",
                    "AC gas refill, fridge and washing machine repairs.",
                    "Gurugram", "122001", "Sector 29", 28.4595, 77.0728, "10", new BigDecimal("499"), VerificationStatus.APPROVED);
            Provider p4 = provider(userRepository, passwordEncoder, "priya.wood@fixi.local", "Provider@123",
                    "Priya Nair", "9811155566", "Priya Carpentry Studio",
                    "Custom shelves, door fixes, and furniture assembly.",
                    "Noida", "201301", "Sector 18", 28.5706, 77.3272, "7", new BigDecimal("399"), VerificationStatus.APPROVED);
            Provider p5 = provider(userRepository, passwordEncoder, "pending.fix@fixi.local", "Provider@123",
                    "Vikram Joshi", "9811166677", "Vikram Quick Fix",
                    "New provider awaiting verification.",
                    "New Delhi", "110024", "Lajpat Nagar", 28.5677, 77.2433, "3", new BigDecimal("249"), VerificationStatus.PENDING);
            providerRepository.saveAll(List.of(p1, p2, p3, p4, p5));

            link(providerServiceRepository, p1, plumbing, new BigDecimal("299"), true);
            link(providerServiceRepository, p1, appliance, new BigDecimal("399"), false);
            link(providerServiceRepository, p2, electrical, new BigDecimal("349"), true);
            link(providerServiceRepository, p2, appliance, new BigDecimal("449"), false);
            link(providerServiceRepository, p3, appliance, new BigDecimal("499"), true);
            link(providerServiceRepository, p3, electrical, new BigDecimal("399"), false);
            link(providerServiceRepository, p4, carpentry, new BigDecimal("399"), true);
            link(providerServiceRepository, p4, painting, new BigDecimal("599"), false);
            link(providerServiceRepository, p5, mobile, new BigDecimal("249"), true);

            for (Provider p : List.of(p1, p2, p3, p4)) {
                for (int d = 1; d <= 6; d++) {
                    ProviderAvailability a = new ProviderAvailability();
                    a.setProvider(p);
                    a.setDayOfWeek(d);
                    a.setStartTime("09:00");
                    a.setEndTime(d == 6 ? "14:00" : "19:00");
                    a.setAvailable(true);
                    availabilityRepository.save(a);
                }
            }

            ProductCategory tools = pcat("tools", "Tools", "औजार", 1);
            ProductCategory fittings = pcat("fittings", "Fittings & Parts", "फिटिंग्स", 2);
            ProductCategory consumables = pcat("consumables", "Consumables", "उपभोग्य", 3);
            productCategoryRepository.saveAll(List.of(tools, fittings, consumables));

            productRepository.save(product(tools, "Adjustable Wrench 10\"", "एडजस्टेबल रिंच", "Chrome vanadium wrench for plumbing and fittings.", new BigDecimal("349"), 40, "piece"));
            productRepository.save(product(tools, "Digital Multimeter", "डिजिटल मल्टीमीटर", "Measure voltage and continuity safely.", new BigDecimal("799"), 25, "piece"));
            productRepository.save(product(fittings, "PVC Elbow 1/2\" (Pack of 5)", "पीवीसी एल्बो", "Standard plumbing elbows.", new BigDecimal("99"), 100, "pack"));
            productRepository.save(product(fittings, "LED Switch Board Module", "एलईडी स्विच बोर्ड", "Modular switch plate with LED indicator.", new BigDecimal("189"), 60, "piece"));
            productRepository.save(product(consumables, "Thread Seal Tape", "थ्रेड सील टेप", "PTFE tape for leak-free joints.", new BigDecimal("49"), 200, "roll"));
            productRepository.save(product(consumables, "Electrical Insulation Tape", "इन्सुलेशन टेप", "Flame-retardant insulation tape.", new BigDecimal("39"), 180, "roll"));
            productRepository.save(product(consumables, "Wood Glue 200ml", "वुड ग्लू", "Strong adhesive for carpentry repairs.", new BigDecimal("129"), 75, "bottle"));
            productRepository.save(product(fittings, "AC Drain Pipe 1m", "एसी ड्रेन पाइप", "Flexible drain pipe for split AC.", new BigDecimal("159"), 50, "piece"));

            // Seed one completed enquiry + real review (not fabricated standalone ratings)
            ServiceEnquiry completed = new ServiceEnquiry();
            completed.setCustomer(customer);
            completed.setProvider(p1);
            completed.setCategory(plumbing);
            completed.setTitle("Kitchen tap leak");
            completed.setDescription("Cold water tap under kitchen sink is dripping continuously.");
            completed.setStatus(EnquiryStatus.COMPLETED);
            completed.setProviderResponse("Replaced washer and tightened connector. Leak fixed.");
            completed = enquiryRepository.save(completed);
            EnquiryStatusHistory h1 = new EnquiryStatusHistory();
            h1.setEnquiry(completed);
            h1.setFromStatus(EnquiryStatus.SUBMITTED);
            h1.setToStatus(EnquiryStatus.COMPLETED);
            h1.setNote("Seeded completed job");
            h1.setChangedByUserId(admin.getId());
            historyRepository.save(h1);

            Review review = new Review();
            review.setEnquiry(completed);
            review.setCustomer(customer);
            review.setProvider(p1);
            review.setRating(5);
            review.setComment("Arrived on time, explained the fix clearly, and cleaned up.");
            reviewRepository.save(review);

            ServiceEnquiry open = new ServiceEnquiry();
            open.setCustomer(customer);
            open.setProvider(p2);
            open.setCategory(electrical);
            open.setTitle("Fan regulator not working");
            open.setDescription("Bedroom ceiling fan only runs at full speed.");
            open.setStatus(EnquiryStatus.SUBMITTED);
            open = enquiryRepository.save(open);
            EnquiryStatusHistory h2 = new EnquiryStatusHistory();
            h2.setEnquiry(open);
            h2.setFromStatus(EnquiryStatus.SUBMITTED);
            h2.setToStatus(EnquiryStatus.SUBMITTED);
            h2.setNote("Enquiry submitted");
            h2.setChangedByUserId(custUser.getId());
            historyRepository.save(h2);
            } // end initial empty-DB seed

            // ddl-auto may add needs_materials as 0 for existing rows — force correct flags.
            java.util.Set<String> labourOnly = java.util.Set.of("cleaning", "maid", "housekeeping");
            for (ServiceCategory c : categoryRepository.findAll()) {
                boolean shouldNeed = !labourOnly.contains(c.getSlug());
                if (c.isNeedsMaterials() != shouldNeed) {
                    c.setNeedsMaterials(shouldNeed);
                    categoryRepository.save(c);
                }
            }
            ensureLabourOnlyCategory(categoryRepository, "maid", "Maid / Housekeeping", "मेड / हाउसकीपिंग", 9);
            ensureLabourOnlyCategory(categoryRepository, "housekeeping", "Housekeeping", "हाउसकीपिंग", 10);

            // ddl-auto may leave @Version null on older enquiry rows → decline/cancel NPE on Long.longValue().
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            Integer patched = tx.execute(status -> enquiryRepository.fixNullOptimisticVersions());
            if (patched != null && patched > 0) {
                org.slf4j.LoggerFactory.getLogger(DataSeeder.class)
                        .info("Patched {} enquiry rows with null optimistic version", patched);
            }

            // MySQL ENUM columns created by older ddl-auto do not gain new values — widen to varchar.
            tx.executeWithoutResult(status -> {
                entityManager.createNativeQuery(
                        "ALTER TABLE service_enquiries MODIFY COLUMN status VARCHAR(40) NOT NULL")
                        .executeUpdate();
                entityManager.createNativeQuery(
                        "ALTER TABLE enquiry_status_history MODIFY COLUMN from_status VARCHAR(40) NOT NULL")
                        .executeUpdate();
                entityManager.createNativeQuery(
                        "ALTER TABLE enquiry_status_history MODIFY COLUMN to_status VARCHAR(40) NOT NULL")
                        .executeUpdate();
                entityManager.createNativeQuery(
                        "ALTER TABLE material_suggestions MODIFY COLUMN customer_decision VARCHAR(40) NOT NULL")
                        .executeUpdate();
            });
        };
    }

    private static void ensureLabourOnlyCategory(ServiceCategoryRepository repo, String slug, String en, String hi, int order) {
        if (repo.findBySlug(slug).isPresent()) return;
        ServiceCategory c = cat(slug, en, hi, en, hi, "sparkle", order, false);
        repo.save(c);
    }

    private static User user(String email, String password, String name, String phone, Role role, PasswordEncoder encoder) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(name);
        u.setPhone(phone);
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    private static ServiceCategory cat(String slug, String en, String hi, String den, String dhi, String icon, int order) {
        return cat(slug, en, hi, den, dhi, icon, order, true);
    }

    private static ServiceCategory cat(String slug, String en, String hi, String den, String dhi, String icon, int order, boolean needsMaterials) {
        ServiceCategory c = new ServiceCategory();
        c.setSlug(slug);
        c.setNameEn(en);
        c.setNameHi(hi);
        c.setDescriptionEn(den);
        c.setDescriptionHi(dhi);
        c.setIconKey(icon);
        c.setSortOrder(order);
        c.setActive(true);
        c.setNeedsMaterials(needsMaterials);
        return c;
    }

    private static Provider provider(UserRepository users, PasswordEncoder encoder, String email, String pass,
                                     String name, String phone, String business, String bio, String city,
                                     String pin, String address, double lat, double lon, String exp,
                                     BigDecimal price, VerificationStatus status) {
        User u = user(email, pass, name, phone, Role.PROVIDER, encoder);
        users.save(u);
        Provider p = new Provider();
        p.setUser(u);
        p.setBusinessName(business);
        p.setBio(bio);
        p.setCity(city);
        p.setPinCode(pin);
        p.setAddressLine(address);
        p.setLatitude(lat);
        p.setLongitude(lon);
        p.setExperienceYears(exp);
        p.setStartingPrice(price);
        p.setVerificationStatus(status);
        p.setAvailableNow(status == VerificationStatus.APPROVED);
        p.setServiceAreaNote("Within ~10 km of " + city);
        return p;
    }

    private static void link(ProviderServiceRepository repo, Provider p, ServiceCategory c, BigDecimal price, boolean primary) {
        ProviderService ps = new ProviderService();
        ps.setProvider(p);
        ps.setCategory(c);
        ps.setBasePrice(price);
        ps.setPrimaryService(primary);
        repo.save(ps);
    }

    private static ProductCategory pcat(String slug, String en, String hi, int order) {
        ProductCategory c = new ProductCategory();
        c.setSlug(slug);
        c.setNameEn(en);
        c.setNameHi(hi);
        c.setSortOrder(order);
        c.setActive(true);
        return c;
    }

    private static Product product(ProductCategory cat, String en, String hi, String desc, BigDecimal price, int stock, String unit) {
        Product p = new Product();
        p.setCategory(cat);
        p.setNameEn(en);
        p.setNameHi(hi);
        p.setDescriptionEn(desc);
        p.setDescriptionHi(desc);
        p.setPrice(price);
        p.setStockQty(stock);
        p.setUnitLabel(unit);
        p.setActive(true);
        return p;
    }
}
