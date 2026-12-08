package com.fixi.entity;

/**
 * Customer response to a provider Mart material suggestion.
 * Local sourcing (ALREADY_HAVE / BOUGHT_LOCALLY / WILL_BUY_MYSELF) must not enter the Mart cart.
 * MART_DEMO_CHECKOUT means a demo Mart order was placed — not a real payment.
 */
public enum MaterialDecision {
    PENDING,
    DECLINED,
    ALREADY_HAVE,
    BOUGHT_LOCALLY,
    /** Customer will source the part themselves (not via FIXI Mart cart). */
    WILL_BUY_MYSELF,
    MART_DEMO_CHECKOUT,

    /** @deprecated Prefer ALREADY_HAVE / BOUGHT_LOCALLY / WILL_BUY_MYSELF / MART_DEMO_CHECKOUT; kept for legacy rows. */
    ACCEPTED
}
