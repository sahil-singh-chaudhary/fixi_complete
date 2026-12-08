# FIXI Human Factors Improvements

**Course posture:** Human Factors in Product Design · teacher evaluation notes  
**Product:** FIXI – Find. Connect. Fix.  
**Branch:** `cursor/fixi-marketplace-fa1f`  
**Stack constraint:** Spring Boot + MySQL + vanilla HTML/CSS/JS (no SPA frameworks)

---

## 1. Principles applied (and where they show up)

| Principle | Working UI evidence |
|-----------|---------------------|
| **Recognition over recall** | Category tiles with icons; breadcrumbs; “Recently viewed” chips; trust legend chips; city pref remembered |
| **Low cognitive load** | One job per section; enquiry required vs optional split; Smart Finder skippable; browse starts with few filters |
| **Visibility of system status** | Loading skeletons; status chips on enquiries; recording status + progress bar; search result counts |
| **Feedback** | Toasts + button busy states; a11y changes confirm visually; sounds optional and never sole channel |
| **Error prevention** | Enquiry validation before submit; checkout confirm; discard recording / remove photos; double-submit disabled |
| **User control** | Cancel enquiry form; discard voice; remove photos; location opt-in; language/sound/a11y toggles; Escape closes a11y |
| **Consistency** | Shared `FixiUI` chips/breadcrumbs/skeletons; 44px touch targets; focus rings |
| **Accessibility** | Skip link; labelled controls; text size / high contrast / reduced motion; EN/HI; keyboard Escape |
| **Trust & transparency** | Labels: Verified / Provider-entered / Customer review / Demo payment; no fabricated ratings or distances |
| **Progressive disclosure** | Voice & Snap collapsed; Smart Finder optional with Skip |

---

## 2. Before → after (evaluation-facing)

### Discovery & landing
- **Before:** Hero pushed Smart Finder equal to browse; categories showed “Loading…” text only; no trust legend; no recent context.  
- **After:** Primary path = browse categories; Smart Finder framed as optional; skeleton loaders; trust chips; recently viewed providers.

### Browse / location
- **Before:** Filters dense; location tip was a single muted line; empty state generic.  
- **After:** Consent banner for geolocation; city preference saved; skeletons while fetching; empty state suggests next actions; result count explains rating source.

### Provider profile & Call
- **Before:** Call used bare `tel:` (often invisible on Windows desktop); phone not shown as primary content.  
- **After:** Full phone always visible (+ light mask hint); Call opens confirmation modal with number, Call now / Copy / Cancel; trust chips distinguish admin verification vs provider-entered bio vs reviews.

### Enquiry
- **Before:** Flat form; optional media present but weak status; hard to undo media.  
- **After:** Required vs optional sections; recording status chip + progress; Discard recording; Remove photo; submit busy state; cancel link; breadcrumbs back to provider.

### Dashboards / Mart
- **Before:** Status as plain pills; thin empty states; checkout demo badge only.  
- **After:** Status chips with semantic colour; empty states with primary CTA; Mart/checkout demo trust chip + confirmation before placing demo order.

### Accessibility panel
- **Before:** Minimal controls, little guidance.  
- **After:** Immediate visual confirmation toasts; larger text option; Escape to close; note that sound never replaces on-screen feedback.

### Engineering baseline vs uploaded “corrections”
Student uploads included a **machine-specific** `WebConfig` path (`C:/Users/Sahil/...`). For evaluation we **rejected** that and kept portable packaging (`classpath:/static/` + optional `fixi.frontend.dir`) so HF testing is not tied to one laptop path. Controllers/DTOs that matched the repo were left as-is.

---

## 3. HCI heuristics mapping (Nielsen-oriented)

| Heuristic | FIXI mapping |
|-----------|--------------|
| Visibility of system status | Skeletons, status chips, recording progress, search counts |
| Match between system & real world | Plain language (“kitchen tap”), city/PIN before GPS jargon |
| User control & freedom | Cancel, discard media, skip Smart Finder, change location mode |
| Consistency & standards | Shared chrome, chips, breadcrumbs, button hierarchy |
| Error prevention | Confirm demo checkout; validate enquiry; disable busy buttons |
| Recognition rather than recall | Categories, recent providers, trust legend, breadcrumbs |
| Flexibility & efficiency | Optional Smart Finder; saved city; compare bar |
| Aesthetic & minimalist design | Hero budget kept lean; one job per section; denser admin left as power-user surface |
| Help users recover from errors | Retry buttons; toast + inline errors; empty-state next steps |
| Help & documentation | Inline help tied to principles; SETUP + this HF report |

---

## 4. HF scenario test checklist

Use after `mvn -DskipTests package && java -jar target/fixi-backend-1.0.0.jar` → http://localhost:8080/

1. **Guest browse:** Open home → categories load with skeletons → open Plumbing → results show Verified / review chips.  
2. **Location consent:** Browse → Use my location → deny → toast explains city fallback; allow → distance sort note appears.  
3. **Recognition:** View a provider → return home/browse → “Recently viewed” chip appears.  
4. **Call (desktop):** Provider profile shows phone → Call → modal shows number → Copy works → Cancel closes.  
5. **Progressive disclosure:** Enquiry → voice/snap collapsed → Record → status “Recording…” → Discard clears audio → submit text-only works.  
6. **Status visibility:** Customer dashboard shows enquiry status chips; Track page timeline readable.  
7. **Demo payment trust:** Mart → cart → checkout shows demo chip → confirm dialog → order history shows DEMO label.  
8. **A11y:** Open panel → A+ / high contrast / reduce motion → visual toast; Escape closes; Tab order reaches controls.  
9. **i18n:** Switch EN/HI → chrome strings update; reload preserves language.  
10. **Sound:** Toggle sound off → actions still show toasts (sound never sole feedback).  
11. **Smart Finder skip:** Open Smart Finder → Skip to browse without filling the form.  
12. **Trust integrity:** Pending provider not listed publicly; ratings only where reviews exist.

Demo accounts (passwords case-sensitive; emails case-insensitive): `customer@fixi.local` / `Customer@123`, `rajesh.plumber@fixi.local` (also `meena.electric@`, `arjun.ac@`, `priya.wood@`) / `Provider@123`, `pending.fix@fixi.local` / `Provider@123` (pending), `admin@fixi.local` / `Admin@123`.

---

## 5. Remaining limitations (honest for grading)

- Admin dashboard remains denser (power-user); further chunking would help novice admins.  
- No live map; distance needs consent + coordinates — city fallback is intentional.  
- Hindi covers chrome/i18n keys; not every dynamic admin string is bilingual.  
- MediaRecorder / geolocation behaviour varies by browser and OS permissions.  
- Compare bar and favourites are useful but could gain undo snackbars.  
- Automated HF usability lab (task timing, SUS) not included — checklist above is for manual course evaluation.

---

## 6. Instructor takeaway

FIXI now demonstrates **working** HF craft: progressive disclosure, trust labelling, consent for location, recoverable media capture, desktop-safe Call confirmation, and status visibility—without faking social proof. Packaging frontend into the jar keeps evaluation environments reproducible.

---

## Behavioural (not cosmetic)

These changes alter **what the product does**, not only how it looks.

| Behaviour | Before | After |
|-----------|--------|-------|
| Guided customer path | Jump between pages with no shared state | Sticky **Service → Location → Pros → Contact** bar with Back/Skip; category + city persist in `localStorage` across home → browse → profile → enquiry |
| Empty results | Generic “nothing here” | One primary next action (Smart Finder / Mart / retry) via `emptyState()` |
| Compare limit | Soft toast only | Adding a 4th is **blocked** with clear warning; chips show selected IDs; × removes without clearing browse filters; **Back to results** restores saved search URL |
| Compare table | Price/rating rows only | Side-by-side **trust columns** (Verified / Provider-entered / Customer review) + phone + remove-per-column |
| Call | Modal with number | Focus **trap** + Escape; after Call, **optional** enquiry prompt (skippable, never forced) |
| Enquiry submit | Could double-click; upload failure lost context | `submitting` guard + busy button; draft autosaved; if media upload fails, **text draft kept** and user warned |
| Provider verification | Status badge only | Plain-language **what to do next** panel (pending / approved / rejected) |
| Availability toggle | Silent checkbox | Immediate toast + live help text describing public visibility change; reverts on API error |
| Accept / Decline | Status dropdown only | Dedicated buttons with **confirm** dialogs before ACCEPTED / REJECTED |
| Mart stock | Stock number only | Out-of-stock disables Add; low-stock warning; cart quantity changes toast |
| Checkout | Redirect to order list | Second confirm for demo payment; lands on **order confirmation summary** page |
| A11y settings | Partial CSS vars | High-contrast / text-size / reduced-motion set on `<html>` and apply **site-wide**; Escape closes modals; Call modal focus trap; skip link; assertive live region on error toasts |
| Hindi | Mostly homepage keys | Critical strings on browse / profile / enquiry / mart / header / journey / compare / cart / checkout |

