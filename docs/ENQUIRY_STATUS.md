# Enquiry status transitions

Existing status names (do not rename):  
`SUBMITTED`, `VIEWED`, `RESPONDED`, `ESTIMATE_SENT`, `ACCEPTED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `REJECTED`.

## Happy paths

| Path | Sequence |
|------|----------|
| Accept then estimate | `SUBMITTED` → **`ACCEPTED`** → **`ESTIMATE_SENT`** → `IN_PROGRESS` → `COMPLETED` |
| Estimate then accept | `SUBMITTED` → **`ESTIMATE_SENT`** → **`ACCEPTED`** → `IN_PROGRESS` → `COMPLETED` |

Optional early steps: `VIEWED`, `RESPONDED` before accept/estimate.

## Provider transition table

| From | Allowed next |
|------|----------------|
| SUBMITTED | VIEWED, RESPONDED, ACCEPTED, ESTIMATE_SENT, REJECTED |
| VIEWED | RESPONDED, ACCEPTED, ESTIMATE_SENT, REJECTED |
| RESPONDED | ACCEPTED, ESTIMATE_SENT, REJECTED |
| ESTIMATE_SENT | ACCEPTED*, IN_PROGRESS, COMPLETED, REJECTED |
| ACCEPTED | ESTIMATE_SENT, IN_PROGRESS, COMPLETED, REJECTED |
| IN_PROGRESS | COMPLETED, REJECTED |
| COMPLETED / CANCELLED / REJECTED | _(none)_ |

\* `ACCEPTED` only if history has **never** recorded Accept (one-time). After Accept → Estimate, Accept is blocked permanently — no return to `ACCEPTED`.

## Customer

Non-terminal → `CANCELLED` only.

## Estimates

- First send from `SUBMITTED` / `VIEWED` / `RESPONDED` / `ACCEPTED`: status → `ESTIMATE_SENT`, **one** timeline event “Estimate sent”.
- Later sends while `ESTIMATE_SENT` or `IN_PROGRESS`: new estimate row labelled **Revision** — **no** status change, **no** second `ESTIMATE_SENT` / `ACCEPTED` history.

## Idempotency

- PATCH to the **same** status: no-op (no history).
- Concurrent updates: pessimistic lock + `@Version`; conflicts return HTTP 409.

Enforced in `EnquiryStatus` + `EnquiryService`; UI mirrors rules on `provider/enquiry-detail.html`.
