# FIXI API Documentation

Base URL: `http://localhost:8080/api`  
Auth: `Authorization: Bearer <JWT>` after login/register.  
Errors: JSON `{ timestamp, status, error, message, details? }`.

## Health

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/health` | No | App status |

## Auth

| Method | Path | Auth | Body |
|--------|------|------|------|
| POST | `/auth/register/customer` | No | email, password, fullName, phone?, addressLine?, city?, pinCode? |
| POST | `/auth/register/provider` | No | email, password, fullName, phone?, businessName, bio?, city?, pinCode?, addressLine?, experienceYears?, startingPrice?, categoryIds[], serviceAreaNote? |
| POST | `/auth/login` | No | email, password |
| GET | `/auth/me` | Yes | Current user profile |

Response: `{ token, userId, email, fullName, role, profileId, verificationStatus }`.

## Discovery (public)

| Method | Path | Query |
|--------|------|-------|
| GET | `/categories` | — |
| GET | `/discovery/search` | categoryId, city, q, availableOnly, lat, lon, sort (`rating\|distance\|price_asc\|price_desc\|name`), maxDistanceKm |
| GET | `/discovery/nearby` | lat*, lon*, categoryId?, maxDistanceKm?, city? |
| GET | `/discovery/smart-finder` | need*, city?, lat?, lon? |
| GET | `/providers/{id}` | Approved providers only |
| POST | `/discovery/compare` | Body `{ providerIds: [1,2,3] }` max 3 |

Distance is computed only when lat/lon are supplied (never fabricated). Ratings average real visible reviews.

## Enquiries & media

| Method | Path | Auth | Notes |
|--------|------|------|-------|
| POST | `/enquiries` | Customer | Create enquiry |
| GET | `/enquiries/mine` | Customer/Provider | Role-scoped list |
| GET | `/enquiries/{id}` | Owner/Admin | Detail + media + timeline |
| PATCH | `/enquiries/{id}/status` | Customer/Provider | `{ status, note?, providerResponse? }` |
| POST | `/enquiries/{id}/audio` | Customer | multipart `file`, optional `durationMs` |
| POST | `/enquiries/{id}/images` | Customer | multipart `file`, optional `caption` |
| POST | `/enquiries/{id}/reviews` | Customer | `{ rating, comment }` after COMPLETED |
| POST | `/enquiries/contact/{providerId}` | Customer | Log CALL contact |
| POST | `/enquiries/{id}/estimates` | Provider | labourCost, materialsCost, estimatedHours, notes |
| GET | `/enquiries/{id}/estimates` | Authenticated | |
| POST | `/enquiries/{id}/materials` | Provider | materialName, productId?, quantitySuggested, notes |
| GET | `/enquiries/{id}/materials` | Authenticated | |

## Favourites

| Method | Path | Auth |
|--------|------|------|
| GET | `/favourites` | Customer |
| POST | `/favourites/{providerId}` | Customer |
| DELETE | `/favourites/{providerId}` | Customer |

## FIXI Mart

| Method | Path | Auth |
|--------|------|------|
| GET | `/product-categories` | No |
| GET | `/products` | No (`?categoryId=`) |
| GET | `/products/{id}` | No |
| GET | `/cart` | Customer |
| POST | `/cart` | Customer `{ productId, quantity }` |
| PUT | `/cart/{productId}` | Customer `{ quantity }` |
| DELETE | `/cart/{productId}` | Customer |
| POST | `/orders/checkout` | Customer `{ shippingAddress, city, pinCode }` → **demoPayment=true**, `paymentLabel=DEMO_CHECKOUT` |
| GET | `/orders` | Customer |
| GET | `/orders/{id}` | Customer |

Checkout decrements stock transactionally and clears the cart.

## Provider

| Method | Path | Auth |
|--------|------|------|
| GET | `/provider/dashboard` | Provider |
| PUT | `/provider/profile` | Provider |
| PUT | `/provider/availability` | Provider body: availability slots[] |

## Admin

| Method | Path | Auth |
|--------|------|------|
| GET | `/admin/stats` | Admin |
| GET | `/admin/users` | Admin |
| PATCH | `/admin/users/{id}/active` | Admin `{ active }` |
| GET | `/admin/providers` | Admin |
| GET | `/admin/providers/pending` | Admin |
| POST | `/admin/providers/{id}/verify` | Admin `{ approve, notes }` |
| POST | `/admin/categories` | Admin upsert |
| POST | `/admin/products` | Admin upsert |
| GET | `/admin/orders` | Admin |
| PATCH | `/admin/orders/{id}/status` | Admin `{ status }` |
| GET | `/admin/reviews` | Admin |
| PATCH | `/admin/reviews/{id}/visibility` | Admin `{ visible }` |
| GET | `/admin/reports` | Admin |
| PATCH | `/admin/reports/{id}` | Admin `{ status }` |

## Static / uploads

- Frontend: `/`, `/index.html`, `/css/**`, `/js/**`, `/pages/**`
- Uploaded media: `/uploads/**`
