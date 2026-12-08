package com.fixi.controller;

import com.fixi.dto.CommonDtos.*;
import com.fixi.security.SecurityUtils;
import com.fixi.security.UserPrincipal;
import com.fixi.service.EnquiryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enquiries")
public class EnquiryController {
    private final EnquiryService enquiryService;

    public EnquiryController(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    @PostMapping
    public EnquiryDto create(@Valid @RequestBody EnquiryRequest req) {
        return enquiryService.create(SecurityUtils.currentUserId(), req);
    }

    @GetMapping("/mine")
    public List<EnquiryDto> mine() {
        UserPrincipal u = SecurityUtils.requireUser();
        if (u.getRole().name().equals("PROVIDER")) {
            return enquiryService.forProvider(u.getId());
        }
        return enquiryService.forCustomer(u.getId());
    }

    @GetMapping("/{id}")
    public EnquiryDto get(@PathVariable Long id) {
        UserPrincipal u = SecurityUtils.requireUser();
        return enquiryService.get(u.getId(), id, u.getRole().name().equals("ADMIN"));
    }

    @PatchMapping("/{id}/status")
    public EnquiryDto status(@PathVariable Long id, @RequestBody StatusUpdateRequest req) {
        UserPrincipal u = SecurityUtils.requireUser();
        boolean isProvider = u.getRole().name().equals("PROVIDER");
        return enquiryService.updateStatus(u.getId(), id, req, isProvider);
    }

    @PostMapping("/{id}/audio")
    public MediaDto audio(@PathVariable Long id,
                          @RequestParam("file") MultipartFile file,
                          @RequestParam(required = false) Long durationMs) {
        return enquiryService.uploadAudio(SecurityUtils.currentUserId(), id, file, durationMs);
    }

    @PostMapping("/{id}/images")
    public MediaDto image(@PathVariable Long id,
                          @RequestParam("file") MultipartFile file,
                          @RequestParam(required = false) String caption) {
        return enquiryService.uploadImage(SecurityUtils.currentUserId(), id, file, caption);
    }

    @PostMapping("/{id}/reviews")
    public ReviewDto review(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int rating = ((Number) body.get("rating")).intValue();
        String comment = body.get("comment") != null ? body.get("comment").toString() : null;
        return enquiryService.addReview(SecurityUtils.currentUserId(), id, rating, comment);
    }

    @PostMapping("/contact/{providerId}")
    public MessageResponse contact(@PathVariable Long providerId, @RequestBody(required = false) Map<String, String> body) {
        String type = body != null ? body.getOrDefault("type", "CALL") : "CALL";
        enquiryService.logContact(SecurityUtils.currentUserId(), providerId, type);
        return new MessageResponse("Contact logged");
    }

    @PostMapping("/{id}/estimates")
    public EstimateDto estimate(@PathVariable Long id, @RequestBody EstimateRequest req) {
        return enquiryService.addEstimate(SecurityUtils.currentUserId(), id, req);
    }

    @GetMapping("/{id}/estimates")
    public List<EstimateDto> estimates(@PathVariable Long id) {
        UserPrincipal u = SecurityUtils.requireUser();
        return enquiryService.estimates(u.getId(), id, u.getRole().name().equals("ADMIN"));
    }

    @PostMapping("/{id}/materials")
    public MaterialDto material(@PathVariable Long id, @Valid @RequestBody MaterialRequest req) {
        return enquiryService.addMaterial(SecurityUtils.currentUserId(), id, req);
    }

    @GetMapping("/{id}/materials")
    public List<MaterialDto> materials(@PathVariable Long id) {
        UserPrincipal u = SecurityUtils.requireUser();
        return enquiryService.materials(u.getId(), id, u.getRole().name().equals("ADMIN"));
    }

    @PatchMapping("/{id}/materials/{materialId}/decision")
    public MaterialDto materialDecision(@PathVariable Long id, @PathVariable Long materialId,
                                        @Valid @RequestBody MaterialDecisionRequest req) {
        return enquiryService.decideMaterial(SecurityUtils.currentUserId(), id, materialId, req.decision());
    }

    /** Authorized media stream — customer, assigned provider, or admin only. */
    @GetMapping("/{id}/media/{type}/{mediaId}")
    public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> media(
            @PathVariable Long id, @PathVariable String type, @PathVariable Long mediaId)
            throws java.io.IOException {
        UserPrincipal u = SecurityUtils.requireUser();
        org.springframework.core.io.Resource resource = enquiryService.loadEnquiryMedia(
                u.getId(), id, type, mediaId, u.getRole().name().equals("ADMIN"));
        String filename = resource.getFilename() != null ? resource.getFilename() : "media";
        String probe = java.nio.file.Files.probeContentType(resource.getFile().toPath());
        org.springframework.http.MediaType mt = probe != null
                ? org.springframework.http.MediaType.parseMediaType(probe)
                : org.springframework.http.MediaType.APPLICATION_OCTET_STREAM;
        return org.springframework.http.ResponseEntity.ok()
                .contentType(mt)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + filename + "\"")
                .body(resource);
    }
}
