# FIXI Testing Guide

## Automated smoke (API)

With the server running on port 8080:

```bash
curl -s http://localhost:8080/api/health
curl -s http://localhost:8080/api/categories | head
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@fixi.local","password":"Customer@123"}'
```

Expect `status: UP`, at least 8 categories, and a JWT `token`.

## End-to-end checklist

### Guest discovery
1. Open http://localhost:8080/ — hero shows **FIXI** branding.
2. Category tiles load from API (not hardcoded arrays).
3. Browse → filter by city `New Delhi` → see approved providers only.
4. Smart Finder: “leaking tap” → plumbing provider(s).
5. Use location (consent) → sort by distance shows km values; deny → city still works.
6. Compare up to 3 providers; 4th selection warns.

### Customer
1. Login `customer@fixi.local` / `Customer@123`.
2. Open a provider → Call uses `tel:` and logs contact if authenticated; no mic required.
3. Enquiry → text required; expand Voice/Snap optionally; submit → track timeline.
4. Favourites add/remove.
5. Mart → add to cart → demo checkout badge visible → place order → stock decreases → order history shows `DEMO_CHECKOUT`.

### Provider
1. Login `rajesh.plumber@fixi.local` / `Provider@123`.
2. Dashboard shows verification + enquiries.
3. Open enquiry → update status, send estimate, suggest material linked to Mart product.
4. Toggle available now; edit profile/availability.

### Admin
1. Login `admin@fixi.local` / `Admin@123`.
2. Stats match DB counts.
3. Approve `pending.fix@fixi.local` provider → they appear in public search.
4. Add category/product; change order status; hide a review.

### Human Factors / a11y
1. Language EN ↔ HI updates chrome strings.
2. Sound toggle off → no tones; on → success/error clicks (never on page load).
3. Accessibility panel: text size, high contrast, reduce motion.
4. Skip link + focus rings on interactive controls.
5. Pending providers never show verified badge; empty reviews say ratings are not fabricated.

### Negative paths
- Wrong password → clear error, no stack dump.
- Cart qty > stock → blocked.
- Review before COMPLETED → rejected.
- Unauthenticated cart/enquiry → redirect/login or 401/403.

## Browser notes

- MediaRecorder needs HTTPS or localhost.
- Allow mic/camera only when testing those optional flows.
