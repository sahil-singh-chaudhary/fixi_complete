package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.Provider;
import com.fixi.entity.ServiceCategory;
import com.fixi.entity.VerificationStatus;
import com.fixi.exception.ApiException;
import com.fixi.repository.ProviderRepository;
import com.fixi.repository.ServiceCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class DiscoveryService {
    private final ServiceCategoryRepository categoryRepository;
    private final ProviderRepository providerRepository;
    private final DtoMapper mapper;
    private final GeoService geoService;

    public DiscoveryService(ServiceCategoryRepository categoryRepository, ProviderRepository providerRepository,
                            DtoMapper mapper, GeoService geoService) {
        this.categoryRepository = categoryRepository;
        this.providerRepository = providerRepository;
        this.mapper = mapper;
        this.geoService = geoService;
    }

    public List<CategoryDto> categories() {
        return categoryRepository.findByActiveTrueOrderBySortOrderAsc().stream().map(mapper::toCategory).toList();
    }

    public List<ProviderSummaryDto> search(Long categoryId, String city, String q, Boolean availableOnly,
                                           Double lat, Double lon, String sort, Double maxDistanceKm) {
        String cityFilter = (city != null && !city.isBlank()) ? city.trim() : null;
        String query = (q != null && !q.isBlank()) ? q.trim() : null;
        boolean avail = availableOnly != null && availableOnly;
        List<Provider> providers = providerRepository.search(categoryId, cityFilter, avail, query);

        List<ProviderSummaryDto> results = providers.stream()
                .map(p -> mapper.toSummary(p, geoService.distanceKm(lat, lon, p.getLatitude(), p.getLongitude())))
                .filter(dto -> maxDistanceKm == null || dto.distanceKm() == null || dto.distanceKm() <= maxDistanceKm)
                .toList();

        String sortKey = sort != null ? sort.toLowerCase(Locale.ROOT) : "rating";
        Comparator<ProviderSummaryDto> cmp = switch (sortKey) {
            case "price_asc" -> Comparator.comparing(d -> d.startingPrice() != null ? d.startingPrice() : java.math.BigDecimal.valueOf(Double.MAX_VALUE));
            case "price_desc" -> Comparator.comparing((ProviderSummaryDto d) -> d.startingPrice() != null ? d.startingPrice() : java.math.BigDecimal.ZERO).reversed();
            case "distance" -> Comparator.comparing(d -> d.distanceKm() != null ? d.distanceKm() : Double.MAX_VALUE);
            case "name" -> Comparator.comparing(ProviderSummaryDto::businessName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing((ProviderSummaryDto d) -> d.averageRating() != null ? d.averageRating() : 0.0).reversed();
        };
        return results.stream().sorted(cmp).toList();
    }

    public ProviderDetailDto getProvider(Long id) {
        return getProvider(id, null, null);
    }

    public ProviderDetailDto getProvider(Long id, Double lat, Double lon) {
        Provider p = providerRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Provider not found"));
        if (p.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Provider not available");
        }
        Double distanceKm = geoService.distanceKm(lat, lon, p.getLatitude(), p.getLongitude());
        return mapper.toDetail(p, distanceKm);
    }

    public List<ProviderDetailDto> compare(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Compare 1 to 3 providers");
        }
        return ids.stream().distinct().limit(3).map(this::getProvider).toList();
    }

    public List<ProviderSummaryDto> smartFinder(String needText, String city, Double lat, Double lon) {
        if (needText == null || needText.isBlank()) {
            return search(null, city, null, true, lat, lon, "distance", null);
        }
        String lower = needText.toLowerCase(Locale.ROOT);
        String[] needWords = lower.split("[^a-zA-Z0-9\u0900-\u097F]+");
        Long categoryId = null;
        for (ServiceCategory c : categoryRepository.findByActiveTrueOrderBySortOrderAsc()) {
            String hay = ((c.getNameEn() != null ? c.getNameEn() : "") + " "
                    + (c.getNameHi() != null ? c.getNameHi() : "") + " "
                    + (c.getSlug() != null ? c.getSlug().replace('-', ' ') : "") + " "
                    + (c.getDescriptionEn() != null ? c.getDescriptionEn() : "") + " "
                    + (c.getDescriptionHi() != null ? c.getDescriptionHi() : "")).toLowerCase(Locale.ROOT);
            if (lower.contains(c.getNameEn().toLowerCase(Locale.ROOT))
                    || lower.contains(c.getSlug().replace('-', ' '))
                    || (c.getNameHi() != null && lower.contains(c.getNameHi()))) {
                categoryId = c.getId();
                break;
            }
            for (String word : needWords) {
                if (word.length() >= 3 && hay.contains(word)) {
                    categoryId = c.getId();
                    break;
                }
            }
            if (categoryId != null) break;
        }
        // Prefer category match over free-text business-name match
        return search(categoryId, city, categoryId != null ? null : needText, true, lat, lon,
                categoryId != null ? "rating" : "distance", null);
    }
}
