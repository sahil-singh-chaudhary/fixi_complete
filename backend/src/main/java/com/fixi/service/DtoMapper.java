package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.*;
import com.fixi.repository.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DtoMapper {
    private final ProviderServiceRepository providerServiceRepository;
    private final ReviewRepository reviewRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final EnquiryAudioRepository audioRepository;
    private final EnquiryImageRepository imageRepository;
    private final EnquiryStatusHistoryRepository historyRepository;

    public DtoMapper(ProviderServiceRepository providerServiceRepository,
                     ReviewRepository reviewRepository,
                     ProviderAvailabilityRepository availabilityRepository,
                     EnquiryAudioRepository audioRepository,
                     EnquiryImageRepository imageRepository,
                     EnquiryStatusHistoryRepository historyRepository) {
        this.providerServiceRepository = providerServiceRepository;
        this.reviewRepository = reviewRepository;
        this.availabilityRepository = availabilityRepository;
        this.audioRepository = audioRepository;
        this.imageRepository = imageRepository;
        this.historyRepository = historyRepository;
    }

    public CategoryDto toCategory(ServiceCategory c) {
        return new CategoryDto(c.getId(), c.getSlug(), c.getNameEn(), c.getNameHi(),
                c.getDescriptionEn(), c.getDescriptionHi(), c.getIconKey(),
                c.isNeedsMaterials(), c.getSortOrder());
    }

    public ProviderSummaryDto toSummary(Provider p, Double distanceKm) {
        List<ProviderService> services = providerServiceRepository.findByProviderId(p.getId());
        List<String> cats = services.stream().map(s -> s.getCategory().getNameEn()).toList();
        Double avg = reviewRepository.averageRating(p.getId());
        long count = reviewRepository.countVisible(p.getId());
        return new ProviderSummaryDto(
                p.getId(), p.getBusinessName(), p.getCity(), p.getPinCode(),
                p.getLatitude(), p.getLongitude(),
                p.getExperienceYears(), p.getStartingPrice(), p.isAvailableNow(),
                p.getVerificationStatus().name(), avg, count, distanceKm, cats, p.getProfilePhotoPath()
        );
    }

    public ProviderDetailDto toDetail(Provider p) {
        return toDetail(p, null);
    }

    public ProviderDetailDto toDetail(Provider p, Double distanceKm) {
        List<ProviderServiceDto> services = providerServiceRepository.findByProviderId(p.getId()).stream()
                .map(s -> new ProviderServiceDto(s.getId(), s.getCategory().getId(),
                        s.getCategory().getNameEn(), s.getCategory().getNameHi(),
                        s.getBasePrice(), s.getNotes(), s.isPrimaryService()))
                .toList();
        List<AvailabilityDto> avail = availabilityRepository.findByProviderIdOrderByDayOfWeekAsc(p.getId()).stream()
                .map(a -> new AvailabilityDto(a.getId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.isAvailable()))
                .toList();
        List<ReviewDto> reviews = reviewRepository.findByProviderIdAndVisibleTrueOrderByCreatedAtDesc(p.getId()).stream()
                .map(r -> new ReviewDto(r.getId(), r.getRating(), r.getComment(),
                        r.getCustomer().getUser().getFullName(), r.getCreatedAt()))
                .toList();
        Double avg = reviewRepository.averageRating(p.getId());
        long count = reviewRepository.countVisible(p.getId());
        Long ownerUserId = p.getUser() != null ? p.getUser().getId() : null;
        String phone = p.getUser() != null ? p.getUser().getPhone() : null;
        String fullName = p.getUser() != null ? p.getUser().getFullName() : null;
        String email = p.getUser() != null ? p.getUser().getEmail() : null;
        return new ProviderDetailDto(
                p.getId(), ownerUserId, p.getBusinessName(), p.getBio(), p.getCity(), p.getPinCode(),
                p.getAddressLine(), p.getLatitude(), p.getLongitude(), p.getExperienceYears(),
                p.getStartingPrice(), p.isAvailableNow(), p.getVerificationStatus().name(),
                p.getServiceAreaNote(), p.getProfilePhotoPath(), phone, fullName, email,
                avg, count, distanceKm, services, avail, reviews
        );
    }

    public EnquiryDto toEnquiry(ServiceEnquiry e) {
        // Authorized media URLs — only customer/provider/admin of this enquiry can open them
        List<MediaDto> audio = audioRepository.findByEnquiryId(e.getId()).stream()
                .map(a -> new MediaDto(a.getId(),
                        "/api/enquiries/" + e.getId() + "/media/audio/" + a.getId(),
                        a.getContentType(), a.getFileSizeBytes(), a.getDurationMs(), null))
                .toList();
        List<MediaDto> images = imageRepository.findByEnquiryId(e.getId()).stream()
                .map(i -> new MediaDto(i.getId(),
                        "/api/enquiries/" + e.getId() + "/media/images/" + i.getId(),
                        i.getContentType(), i.getFileSizeBytes(), null, i.getCaption()))
                .toList();
        List<StatusHistoryDto> timeline = historyRepository.findByEnquiryIdOrderByChangedAtAsc(e.getId()).stream()
                .map(h -> new StatusHistoryDto(
                        h.getFromStatus() != null ? h.getFromStatus().name() : null,
                        h.getToStatus().name(), h.getNote(), h.getChangedAt()))
                .toList();
        boolean needsMaterials = e.getCategory() == null || e.getCategory().isNeedsMaterials();
        Long customerUserId = e.getCustomer() != null && e.getCustomer().getUser() != null
                ? e.getCustomer().getUser().getId() : null;
        Long providerUserId = e.getProvider() != null && e.getProvider().getUser() != null
                ? e.getProvider().getUser().getId() : null;
        return new EnquiryDto(
                e.getId(), e.getCustomer().getId(), customerUserId, e.getCustomer().getUser().getFullName(),
                e.getProvider().getId(), providerUserId, e.getProvider().getBusinessName(),
                e.getCategory() != null ? e.getCategory().getId() : null,
                e.getCategory() != null ? e.getCategory().getNameEn() : null,
                needsMaterials,
                e.getTitle(), e.getDescription(), e.getPreferredTimeNote(), e.getLocationNote(),
                e.getStatus().name(), e.getProviderResponse(), e.getCreatedAt(), e.getUpdatedAt(),
                audio, images, timeline
        );
    }

    public MaterialDto toMaterial(MaterialSuggestion m) {
        Product p = m.getProduct();
        String martUrl = null;
        if (p != null) {
            martUrl = "/pages/customer/mart.html?productId=" + p.getId()
                    + "&enquiryId=" + m.getEnquiry().getId()
                    + "&suggestionId=" + m.getId();
        }
        return new MaterialDto(
                m.getId(), m.getEnquiry().getId(),
                p != null ? p.getId() : null,
                m.getMaterialName(),
                p != null ? p.getNameEn() : m.getMaterialName(),
                p != null ? p.getDescriptionEn() : null,
                p != null ? p.getPrice() : null,
                martUrl,
                m.getQuantitySuggested(), m.getNotes(),
                m.getCustomerDecision() != null ? m.getCustomerDecision().name() : MaterialDecision.PENDING.name(),
                m.getCreatedAt()
        );
    }

    public ProductDto toProduct(Product p) {
        return new ProductDto(p.getId(), p.getCategory().getId(), p.getCategory().getNameEn(),
                p.getCategory().getNameHi(), p.getNameEn(), p.getNameHi(), p.getDescriptionEn(),
                p.getDescriptionHi(), p.getPrice(), p.getStockQty(), p.getUnitLabel(),
                p.getImagePath(), p.isActive());
    }
}
