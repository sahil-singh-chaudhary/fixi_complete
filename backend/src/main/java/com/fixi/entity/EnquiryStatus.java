package com.fixi.entity;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Enquiry lifecycle statuses (existing names — do not rename).
 *
 * <pre>
 * Typical happy paths (provider-driven):
 *   A) SUBMITTED → ACCEPTED → ESTIMATE_SENT → IN_PROGRESS → COMPLETED
 *   B) SUBMITTED → ESTIMATE_SENT → ACCEPTED → IN_PROGRESS → COMPLETED
 *
 * Optional early steps: VIEWED, RESPONDED before accept/estimate.
 * Customer may decline a price offer via ESTIMATE_DECLINED (not REJECTED).
 * Terminal: COMPLETED, CANCELLED, REJECTED.
 *
 * Rules enforced in EnquiryService / {@link #allowedNext(EnquiryStatus, boolean)}:
 *   - ACCEPTED may be entered at most once (never again after leaving it).
 *   - ESTIMATE_SENT may be entered once as a status step; later estimate posts are revisions
 *     (new estimate rows) without bouncing status back through ACCEPTED.
 *   - Provider REJECTED closes the enquiry; customer ESTIMATE_DECLINED asks for a revision.
 *   - Same-status PATCH is a no-op (no history spam).
 * </pre>
 */
public enum EnquiryStatus {
    SUBMITTED,
    VIEWED,
    RESPONDED,
    ESTIMATE_SENT,
    ESTIMATE_DECLINED,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    REJECTED;

    private static final Map<EnquiryStatus, Set<EnquiryStatus>> PROVIDER = new EnumMap<>(EnquiryStatus.class);
    private static final Map<EnquiryStatus, Set<EnquiryStatus>> CUSTOMER = new EnumMap<>(EnquiryStatus.class);

    static {
        PROVIDER.put(SUBMITTED, EnumSet.of(VIEWED, RESPONDED, ACCEPTED, ESTIMATE_SENT, REJECTED));
        PROVIDER.put(VIEWED, EnumSet.of(RESPONDED, ACCEPTED, ESTIMATE_SENT, REJECTED));
        PROVIDER.put(RESPONDED, EnumSet.of(ACCEPTED, ESTIMATE_SENT, REJECTED));
        // Estimate-first: may Accept once. After Accept→Estimate, cannot return to ACCEPTED
        // (blocked separately via history check in EnquiryService).
        PROVIDER.put(ESTIMATE_SENT, EnumSet.of(ACCEPTED, IN_PROGRESS, COMPLETED, REJECTED));
        PROVIDER.put(ESTIMATE_DECLINED, EnumSet.of(ESTIMATE_SENT, ACCEPTED, IN_PROGRESS, COMPLETED, REJECTED));
        PROVIDER.put(ACCEPTED, EnumSet.of(ESTIMATE_SENT, IN_PROGRESS, COMPLETED, REJECTED));
        PROVIDER.put(IN_PROGRESS, EnumSet.of(COMPLETED, REJECTED));
        PROVIDER.put(COMPLETED, EnumSet.noneOf(EnquiryStatus.class));
        PROVIDER.put(CANCELLED, EnumSet.noneOf(EnquiryStatus.class));
        PROVIDER.put(REJECTED, EnumSet.noneOf(EnquiryStatus.class));

        CUSTOMER.put(SUBMITTED, EnumSet.of(CANCELLED));
        CUSTOMER.put(VIEWED, EnumSet.of(CANCELLED));
        CUSTOMER.put(RESPONDED, EnumSet.of(CANCELLED));
        // Decline the price offer (revision) vs cancel the whole enquiry — never REJECTED (provider-only).
        CUSTOMER.put(ESTIMATE_SENT, EnumSet.of(ESTIMATE_DECLINED, CANCELLED));
        CUSTOMER.put(ESTIMATE_DECLINED, EnumSet.of(CANCELLED));
        CUSTOMER.put(ACCEPTED, EnumSet.of(CANCELLED));
        CUSTOMER.put(IN_PROGRESS, EnumSet.of(CANCELLED));
        CUSTOMER.put(COMPLETED, EnumSet.noneOf(EnquiryStatus.class));
        CUSTOMER.put(CANCELLED, EnumSet.noneOf(EnquiryStatus.class));
        CUSTOMER.put(REJECTED, EnumSet.noneOf(EnquiryStatus.class));
    }

    public static boolean isTerminal(EnquiryStatus s) {
        return s == COMPLETED || s == CANCELLED || s == REJECTED;
    }

    /** Statuses from which Accept is a valid next step (before history one-time check). */
    public static boolean canAttemptAcceptFrom(EnquiryStatus current) {
        return current == SUBMITTED || current == VIEWED || current == RESPONDED
                || current == ESTIMATE_SENT || current == ESTIMATE_DECLINED;
    }

    /** Statuses from which Reject (decline inquiry) is allowed for providers. */
    public static boolean canRejectFrom(EnquiryStatus current) {
        return !isTerminal(current);
    }

    /** Customer declining a sent estimate (asks for revision — not closing as REJECTED). */
    public static boolean canDeclineEstimateFrom(EnquiryStatus current) {
        return current == ESTIMATE_SENT;
    }

    public static boolean allowsEstimate(EnquiryStatus current) {
        return current == SUBMITTED || current == VIEWED || current == RESPONDED
                || current == ACCEPTED || current == ESTIMATE_SENT || current == ESTIMATE_DECLINED
                || current == IN_PROGRESS;
    }

    public static Set<EnquiryStatus> allowedNext(EnquiryStatus current, boolean provider) {
        Map<EnquiryStatus, Set<EnquiryStatus>> map = provider ? PROVIDER : CUSTOMER;
        return map.getOrDefault(current, EnumSet.noneOf(EnquiryStatus.class));
    }

    public static boolean canTransition(EnquiryStatus from, EnquiryStatus to, boolean provider) {
        if (from == null || to == null) return false;
        if (from == to) return true; // idempotent no-op handled by service
        return allowedNext(from, provider).contains(to);
    }
}
