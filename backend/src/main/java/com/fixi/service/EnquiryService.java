package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.*;
import com.fixi.exception.ApiException;
import com.fixi.repository.*;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EnquiryService {
    private final ServiceEnquiryRepository enquiryRepository;
    private final CustomerRepository customerRepository;
    private final ProviderRepository providerRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final EnquiryStatusHistoryRepository historyRepository;
    private final EnquiryAudioRepository audioRepository;
    private final EnquiryImageRepository imageRepository;
    private final ReviewRepository reviewRepository;
    private final ContactHistoryRepository contactHistoryRepository;
    private final RepairEstimateRepository estimateRepository;
    private final MaterialSuggestionRepository materialRepository;
    private final ProductRepository productRepository;
    private final NotificationRepository notificationRepository;
    private final FileStorageService fileStorageService;
    private final DtoMapper mapper;
    private final EntityManager entityManager;

    public EnquiryService(ServiceEnquiryRepository enquiryRepository, CustomerRepository customerRepository,
                          ProviderRepository providerRepository, ServiceCategoryRepository categoryRepository,
                          EnquiryStatusHistoryRepository historyRepository, EnquiryAudioRepository audioRepository,
                          EnquiryImageRepository imageRepository, ReviewRepository reviewRepository,
                          ContactHistoryRepository contactHistoryRepository, RepairEstimateRepository estimateRepository,
                          MaterialSuggestionRepository materialRepository, ProductRepository productRepository,
                          NotificationRepository notificationRepository, FileStorageService fileStorageService,
                          DtoMapper mapper, EntityManager entityManager) {
        this.enquiryRepository = enquiryRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
        this.historyRepository = historyRepository;
        this.audioRepository = audioRepository;
        this.imageRepository = imageRepository;
        this.reviewRepository = reviewRepository;
        this.contactHistoryRepository = contactHistoryRepository;
        this.estimateRepository = estimateRepository;
        this.materialRepository = materialRepository;
        this.productRepository = productRepository;
        this.notificationRepository = notificationRepository;
        this.fileStorageService = fileStorageService;
        this.mapper = mapper;
        this.entityManager = entityManager;
    }

    private Customer requireCustomer(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Customer profile required"));
    }

    private Provider requireProvider(Long userId) {
        return providerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Provider profile required"));
    }

    /** True when customer and provider listings belong to the same login. */
    private boolean isSelfServiceEnquiry(Customer customer, Provider provider) {
        if (customer == null || customer.getUser() == null || provider == null || provider.getUser() == null) {
            return false;
        }
        return customer.getUser().getId().equals(provider.getUser().getId());
    }

    /** Block create/accept when the enquiry is against the actor's own provider listing. */
    private void assertNotSelfService(Customer customer, Provider provider) {
        if (isSelfServiceEnquiry(customer, provider)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Self-service enquiry is not allowed — customer and provider are the same account");
        }
    }

    @Transactional
    public EnquiryDto create(Long userId, EnquiryRequest req) {
        Customer customer = requireCustomer(userId);
        Provider provider = providerRepository.findById(req.providerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Provider not found"));
        if (provider.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provider is not verified yet");
        }
        if (provider.getUser() != null && provider.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "You cannot enquire about your own provider listing");
        }
        assertNotSelfService(customer, provider);
        ServiceEnquiry e = new ServiceEnquiry();
        e.setCustomer(customer);
        e.setProvider(provider);
        if (req.categoryId() != null) {
            e.setCategory(categoryRepository.findById(req.categoryId()).orElse(null));
        }
        e.setTitle(req.title());
        e.setDescription(req.description());
        e.setPreferredTimeNote(req.preferredTimeNote());
        e.setLocationNote(req.locationNote());
        e.setStatus(EnquiryStatus.SUBMITTED);
        e = enquiryRepository.save(e);
        addHistory(e, null, EnquiryStatus.SUBMITTED, "Enquiry submitted", userId);
        notify(provider.getUser(), "New enquiry", "You received a new enquiry: " + e.getTitle(), "ENQUIRY");
        return mapper.toEnquiry(e);
    }

    public List<EnquiryDto> forCustomer(Long userId) {
        Customer c = requireCustomer(userId);
        return enquiryRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream().map(mapper::toEnquiry).toList();
    }

    public List<EnquiryDto> forProvider(Long userId) {
        Provider p = requireProvider(userId);
        Long providerUserId = p.getUser().getId();
        return enquiryRepository.findByProviderIdOrderByCreatedAtDesc(p.getId()).stream()
                // Never surface self-service jobs (same user on both sides) as acceptables.
                .filter(e -> e.getCustomer() == null
                        || e.getCustomer().getUser() == null
                        || !providerUserId.equals(e.getCustomer().getUser().getId()))
                .map(mapper::toEnquiry)
                .toList();
    }

    public EnquiryDto get(Long userId, Long id, boolean admin) {
        ServiceEnquiry e = enquiryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
        if (!admin) {
            Long custUser = e.getCustomer().getUser().getId();
            Long provUser = e.getProvider().getUser().getId();
            if (!userId.equals(custUser) && !userId.equals(provUser)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to view this enquiry");
            }
        }
        return mapper.toEnquiry(e);
    }

    @Transactional
    public EnquiryDto updateStatus(Long userId, Long id, StatusUpdateRequest req, boolean isProvider) {
        if (userId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enquiry id is required");
        }
        if (req == null || req.status() == null || req.status().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Status is required");
        }
        ServiceEnquiry e = loadEnquiryForUpdate(id);
        if (isProvider && !e.getProvider().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your enquiry");
        }
        if (!isProvider && !e.getCustomer().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your enquiry");
        }
        if (isProvider) {
            assertNotSelfService(e.getCustomer(), e.getProvider());
        }
        EnquiryStatus next;
        try {
            next = EnquiryStatus.valueOf(req.status().trim().toUpperCase());
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status");
        }
        EnquiryStatus prev = e.getStatus();

        // Idempotent: same status → optional response update, no history spam
        if (prev == next) {
            if (isProvider && req.providerResponse() != null && !req.providerResponse().isBlank()) {
                e.setProviderResponse(req.providerResponse());
                enquiryRepository.save(e);
            }
            return mapper.toEnquiry(e);
        }

        assertValidTransition(e, prev, next, isProvider);

        e.setStatus(next);
        if (isProvider && req.providerResponse() != null && !req.providerResponse().isBlank()) {
            e.setProviderResponse(req.providerResponse());
        }
        enquiryRepository.save(e);
        addHistory(e, prev, next, req.note(), userId);
        notify(isProvider ? e.getCustomer().getUser() : e.getProvider().getUser(),
                "Enquiry update", "Status changed to " + next.name(), "ENQUIRY");
        return mapper.toEnquiry(e);
    }

    @Transactional
    public MediaDto uploadAudio(Long userId, Long enquiryId, MultipartFile file, Long durationMs) {
        ServiceEnquiry e = ownedByCustomer(userId, enquiryId);
        String path = fileStorageService.storeAudio(file);
        EnquiryAudio audio = new EnquiryAudio();
        audio.setEnquiry(e);
        audio.setFilePath(path);
        audio.setContentType(file.getContentType());
        audio.setFileSizeBytes(file.getSize());
        audio.setDurationMs(durationMs);
        audio = audioRepository.save(audio);
        return new MediaDto(audio.getId(), "/uploads/" + path, audio.getContentType(),
                audio.getFileSizeBytes(), audio.getDurationMs(), null);
    }

    @Transactional
    public MediaDto uploadImage(Long userId, Long enquiryId, MultipartFile file, String caption) {
        ServiceEnquiry e = ownedByCustomer(userId, enquiryId);
        String path = fileStorageService.storeImage(file);
        EnquiryImage image = new EnquiryImage();
        image.setEnquiry(e);
        image.setFilePath(path);
        image.setContentType(file.getContentType());
        image.setFileSizeBytes(file.getSize());
        image.setCaption(caption);
        image = imageRepository.save(image);
        return new MediaDto(image.getId(), "/uploads/" + path, image.getContentType(),
                image.getFileSizeBytes(), null, caption);
    }

    @Transactional
    public ReviewDto addReview(Long userId, Long enquiryId, int rating, String comment) {
        if (rating < 1 || rating > 5) throw new ApiException(HttpStatus.BAD_REQUEST, "Rating must be 1-5");
        ServiceEnquiry e = ownedByCustomer(userId, enquiryId);
        if (e.getStatus() != EnquiryStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reviews are allowed after completion");
        }
        if (reviewRepository.findByEnquiryId(enquiryId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Review already submitted");
        }
        Review r = new Review();
        r.setEnquiry(e);
        r.setCustomer(e.getCustomer());
        r.setProvider(e.getProvider());
        r.setRating(rating);
        r.setComment(comment);
        r = reviewRepository.save(r);
        return new ReviewDto(r.getId(), r.getRating(), r.getComment(), e.getCustomer().getUser().getFullName(), r.getCreatedAt());
    }

    @Transactional
    public void logContact(Long userId, Long providerId, String type) {
        Customer c = requireCustomer(userId);
        Provider p = providerRepository.findById(providerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Provider not found"));
        ContactHistory h = new ContactHistory();
        h.setCustomer(c);
        h.setProvider(p);
        h.setContactType(type != null ? type : "CALL");
        contactHistoryRepository.save(h);
    }

    /**
     * Lock enquiry for update. Legacy rows may have null @Version after ddl-auto;
     * Hibernate then NPEs on Long.longValue() — patch DB and reload a clean snapshot.
     */
    private ServiceEnquiry loadEnquiryForUpdate(Long id) {
        ServiceEnquiry e = enquiryRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
        if (e.getVersion() == null) {
            enquiryRepository.fixNullOptimisticVersionForId(id);
            entityManager.flush();
            entityManager.detach(e);
            e = enquiryRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
            if (e.getVersion() == null) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Enquiry version missing — refresh and try again");
            }
        }
        return e;
    }

    @Transactional
    public EstimateDto addEstimate(Long userId, Long enquiryId, EstimateRequest req) {
        Provider provider = requireProvider(userId);
        ServiceEnquiry e = loadEnquiryForUpdate(enquiryId);
        if (!e.getProvider().getId().equals(provider.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your enquiry");
        }
        EnquiryStatus prev = e.getStatus();
        if (!EnquiryStatus.allowsEstimate(prev)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cannot send an estimate while status is " + prev.name());
        }

        boolean alreadyHasEstimate = !estimateRepository.findByEnquiryIdOrderByCreatedAtDesc(enquiryId).isEmpty();
        // After customer declines an estimate, a new send must move ESTIMATE_DECLINED → ESTIMATE_SENT.
        boolean fromDeclined = prev == EnquiryStatus.ESTIMATE_DECLINED;
        // Quiet revision: already on ESTIMATE_SENT / IN_PROGRESS (same status, new estimate row).
        boolean quietRevision = !fromDeclined && (prev == EnquiryStatus.ESTIMATE_SENT
                || prev == EnquiryStatus.IN_PROGRESS
                || (alreadyHasEstimate && prev == EnquiryStatus.ESTIMATE_SENT));

        String notes = req.notes() != null ? req.notes().trim() : "";
        if (quietRevision || fromDeclined) {
            if (notes.isBlank()) {
                notes = fromDeclined ? "Revised estimate after customer decline" : "Estimate revised";
            } else if (!notes.toLowerCase().startsWith("revision")) {
                notes = "Revision: " + notes;
            }
        }

        RepairEstimate est = new RepairEstimate();
        est.setEnquiry(e);
        est.setLabourCost(req.labourCost() != null ? req.labourCost() : BigDecimal.ZERO);
        est.setMaterialsCost(req.materialsCost() != null ? req.materialsCost() : BigDecimal.ZERO);
        est.setTotalCost(est.getLabourCost().add(est.getMaterialsCost()));
        est.setEstimatedHours(req.estimatedHours());
        est.setNotes(notes);
        est = estimateRepository.save(est);

        if (quietRevision) {
            // Keep status. Do not re-enter ESTIMATE_SENT or bounce via ACCEPTED — no timeline spam.
            notify(e.getCustomer().getUser(), "Estimate revised",
                    "An updated estimate is available for: " + e.getTitle(), "ESTIMATE");
        } else {
            // First estimate, or revised offer after ESTIMATE_DECLINED
            e.setStatus(EnquiryStatus.ESTIMATE_SENT);
            enquiryRepository.save(e);
            addHistory(e, prev, EnquiryStatus.ESTIMATE_SENT,
                    fromDeclined ? "Revised estimate sent" : "Estimate sent", userId);
            notify(e.getCustomer().getUser(), fromDeclined ? "Revised estimate" : "Estimate ready",
                    "An estimate is available for: " + e.getTitle(), "ESTIMATE");
        }

        return new EstimateDto(est.getId(), e.getId(), est.getLabourCost(), est.getMaterialsCost(),
                est.getTotalCost(), est.getEstimatedHours(), est.getNotes(), est.getCreatedAt());
    }

    public List<EstimateDto> estimates(Long userId, Long enquiryId, boolean admin) {
        assertCanViewEnquiry(userId, enquiryId, admin);
        return estimateRepository.findByEnquiryIdOrderByCreatedAtDesc(enquiryId).stream()
                .map(est -> new EstimateDto(est.getId(), enquiryId, est.getLabourCost(), est.getMaterialsCost(),
                        est.getTotalCost(), est.getEstimatedHours(), est.getNotes(), est.getCreatedAt()))
                .toList();
    }

    @Transactional
    public MaterialDto addMaterial(Long userId, Long enquiryId, MaterialRequest req) {
        Provider provider = requireProvider(userId);
        ServiceEnquiry e = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
        if (!e.getProvider().getId().equals(provider.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your enquiry");
        }
        if (e.getCategory() != null && !e.getCategory().isNeedsMaterials()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This service category does not use Mart materials");
        }
        if (req.productId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Pick a FIXI Mart product");
        }
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Mart product not found"));
        if (!product.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Product is not available in Mart");
        }
        MaterialSuggestion m = new MaterialSuggestion();
        m.setEnquiry(e);
        m.setProduct(product);
        m.setMaterialName(product.getNameEn());
        m.setQuantitySuggested(req.quantitySuggested() > 0 ? req.quantitySuggested() : 1);
        m.setNotes(req.notes());
        m.setCustomerDecision(MaterialDecision.PENDING);
        m = materialRepository.save(m);
        notify(e.getCustomer().getUser(), "Material suggested",
                "Provider suggested " + product.getNameEn() + " from FIXI Mart", "MATERIAL");
        return mapper.toMaterial(m);
    }

    public List<MaterialDto> materials(Long userId, Long enquiryId, boolean admin) {
        assertCanViewEnquiry(userId, enquiryId, admin);
        return materialRepository.findByEnquiryId(enquiryId).stream()
                .map(mapper::toMaterial)
                .toList();
    }

    @Transactional
    public MaterialDto decideMaterial(Long userId, Long enquiryId, Long materialId, String decisionRaw) {
        ServiceEnquiry e = ownedByCustomer(userId, enquiryId);
        MaterialSuggestion m = materialRepository.findById(materialId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Suggestion not found"));
        if (!m.getEnquiry().getId().equals(e.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Suggestion not on this enquiry");
        }
        MaterialDecision decision;
        try {
            decision = MaterialDecision.valueOf(decisionRaw.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "decision must be PENDING, DECLINED, ALREADY_HAVE, BOUGHT_LOCALLY, WILL_BUY_MYSELF, or MART_DEMO_CHECKOUT");
        }
        // Local sourcing / decline only records status — never mutates Mart cart.
        m.setCustomerDecision(decision);
        materialRepository.save(m);
        String label = switch (decision) {
            case ALREADY_HAVE -> "already has";
            case BOUGHT_LOCALLY -> "bought locally";
            case WILL_BUY_MYSELF -> "will buy themselves";
            case MART_DEMO_CHECKOUT -> "completed demo Mart checkout for";
            case DECLINED -> "declined";
            default -> "updated";
        };
        notify(e.getProvider().getUser(), "Material update",
                e.getCustomer().getUser().getFullName() + " " + label + " " + m.getMaterialName(), "MATERIAL");
        return mapper.toMaterial(m);
    }

    /** Mark suggestions as demo-Mart checkout after a demo order (not a real purchase claim). */
    @Transactional
    public void markSuggestionsDemoCheckout(Long userId, java.util.Collection<Long> suggestionIds) {
        if (suggestionIds == null || suggestionIds.isEmpty()) return;
        for (Long sid : suggestionIds) {
            if (sid == null) continue;
            MaterialSuggestion m = materialRepository.findById(sid).orElse(null);
            if (m == null) continue;
            if (!m.getEnquiry().getCustomer().getUser().getId().equals(userId)) continue;
            m.setCustomerDecision(MaterialDecision.MART_DEMO_CHECKOUT);
            materialRepository.save(m);
        }
    }

    public org.springframework.core.io.Resource loadEnquiryMedia(Long userId, Long enquiryId,
                                                                 String type, Long mediaId, boolean admin) {
        assertCanViewEnquiry(userId, enquiryId, admin);
        String relative;
        if ("images".equals(type)) {
            EnquiryImage img = imageRepository.findById(mediaId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Image not found"));
            if (!img.getEnquiry().getId().equals(enquiryId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Image not on this enquiry");
            }
            relative = img.getFilePath();
        } else if ("audio".equals(type)) {
            EnquiryAudio audio = audioRepository.findById(mediaId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Audio not found"));
            if (!audio.getEnquiry().getId().equals(enquiryId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Audio not on this enquiry");
            }
            relative = audio.getFilePath();
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "type must be images or audio");
        }
        java.nio.file.Path path = fileStorageService.resolve(relative);
        if (!java.nio.file.Files.exists(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File missing on disk");
        }
        return new org.springframework.core.io.FileSystemResource(path);
    }

    private void assertCanViewEnquiry(Long userId, Long enquiryId, boolean admin) {
        if (admin) return;
        ServiceEnquiry e = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
        Long custUser = e.getCustomer().getUser().getId();
        Long provUser = e.getProvider().getUser().getId();
        if (!userId.equals(custUser) && !userId.equals(provUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to view this enquiry");
        }
    }

    private ServiceEnquiry ownedByCustomer(Long userId, Long enquiryId) {
        ServiceEnquiry e = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enquiry not found"));
        if (!e.getCustomer().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your enquiry");
        }
        return e;
    }

    private void assertValidTransition(ServiceEnquiry e, EnquiryStatus prev, EnquiryStatus next, boolean isProvider) {
        if (!EnquiryStatus.canTransition(prev, next, isProvider)) {
            String hint = "";
            if (!isProvider && next == EnquiryStatus.REJECTED) {
                hint = " Customers decline a sent estimate with ESTIMATE_DECLINED (revision), "
                        + "or cancel the enquiry with CANCELLED — REJECTED is provider-only.";
            } else if (isProvider && next == EnquiryStatus.ESTIMATE_DECLINED) {
                hint = " ESTIMATE_DECLINED is the customer action for declining a price offer.";
            } else if (isProvider && next == EnquiryStatus.CANCELLED) {
                hint = " Providers decline inquiries with REJECTED, not CANCELLED.";
            }
            throw new ApiException(HttpStatus.CONFLICT,
                    "Invalid status change: " + prev.name() + " → " + next.name() + "." + hint);
        }
        if (next == EnquiryStatus.ACCEPTED) {
            if (!EnquiryStatus.canAttemptAcceptFrom(prev)) {
                throw new ApiException(HttpStatus.CONFLICT, "Cannot accept from status " + prev.name());
            }
            if (hasBeenAccepted(e.getId())) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Enquiry was already accepted — Accept cannot run again");
            }
        }
        if (next == EnquiryStatus.REJECTED) {
            if (!isProvider) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Only the provider can decline (REJECTED) an inquiry");
            }
            if (!EnquiryStatus.canRejectFrom(prev)) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Cannot decline this enquiry from status " + prev.name());
            }
        }
        if (next == EnquiryStatus.ESTIMATE_DECLINED) {
            if (isProvider) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Providers cannot set ESTIMATE_DECLINED — decline the inquiry with REJECTED, "
                                + "or send a revised estimate");
            }
            if (!EnquiryStatus.canDeclineEstimateFrom(prev)) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Decline estimate is only available when status is ESTIMATE_SENT");
            }
        }
        if (next == EnquiryStatus.CANCELLED && isProvider) {
            throw new ApiException(HttpStatus.CONFLICT, "Providers decline with REJECTED, not CANCELLED");
        }
    }

    private boolean hasBeenAccepted(Long enquiryId) {
        return historyRepository.findByEnquiryIdOrderByChangedAtAsc(enquiryId).stream()
                .anyMatch(h -> h.getToStatus() == EnquiryStatus.ACCEPTED);
    }

    private void addHistory(ServiceEnquiry e, EnquiryStatus from, EnquiryStatus to, String note, Long userId) {
        if (from != null && from == to) {
            return; // never spam identical transitions
        }
        EnquiryStatusHistory h = new EnquiryStatusHistory();
        h.setEnquiry(e);
        h.setFromStatus(from != null ? from : to);
        h.setToStatus(to);
        h.setNote(note);
        h.setChangedByUserId(userId);
        historyRepository.save(h);
    }

    private void notify(User user, String title, String message, String type) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        notificationRepository.save(n);
    }
}
