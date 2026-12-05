# WasteWise – Project Plan, Design Notes & Traceability

## 1. Delivery plan (12 weeks, MCA 2026-27)
| Weeks | Phase | Output |
|---|---|---|
| 1–2 | Requirements & analysis | Finalised synopsis, use-case list, FR1–FR18 sign-off by guide |
| 3 | Design | ER diagram, table design (3NF), status state-machine, wireframes, class/sequence diagrams (draw.io) |
| 4 | Foundation | Maven project, schema, DB pool, password hashing, login/registration, role filter |
| 5–6 | Core modules | Listing CRUD, expiry tracking, nearby search, accept + pickup scheduling |
| 7 | Trust & safety | NGO verification by admin, safety checklist, completion rules |
| 8 | Reporting | Impact dashboards (donor / NGO / admin), history |
| 9 | Hardening | CSRF, XSS escaping, brute-force guard, concurrency tests |
| 10 | Testing | Test-case document (use `tests/e2e.py` as the automation base), bug fixing |
| 11 | Deployment | Docker image, cloud/VPS hosting, HTTPS, backups, pilot with 1–2 real NGOs / caterers |
| 12 | Documentation & viva | Final report, user manual, slides, demo script |

**Status of this repository:** weeks 4–9 are implemented and tested; what remains for you is the *documentation* (diagrams, report, test-case sheet), the *deployment* and a *pilot*.

## 2. Status lifecycle (one source of truth: `food_listings.status`)
```
Available ──accept──▶ Accepted ──donor confirms──▶ Confirmed ──NGO completes──▶ Completed
   │  ▲                  │  ▲                          │
   │  └──── NGO withdraws┘  └──────────────────────────┤
   ├── expiry time passes ─▶ Expired                    └─ NGO rejects unsafe food ─▶ Cancelled
   └── donor cancels (any non-final state) ───────────────▶ Cancelled
```
`donations.status` mirrors it from Accepted onward. Completion is only possible when: status = Confirmed, donor checklist fully ticked, NGO quality checks ticked, and the food is still within its expiry time — all enforced in SQL/DAO, not just the UI.

## 3. Requirement traceability
| Req. | Where implemented |
|---|---|
| FR1, FR6 register/login/logout | `RegisterServlet`, `LoginServlet`, `UserDAO` |
| FR2 add/edit/cancel listings | `DonorServlet`, `ListingDAO.insert/update/cancel` |
| FR3 view accepted requests, confirm pickup | `donor/dashboard.jsp`, `ListingDAO.confirm` |
| FR4 donor safety checklist | `donor/checklist.jsp`, `ListingDAO.saveDonorChecklist` |
| FR5, FR11 history + impact | `StatsDAO`, `_stats.jspf` |
| FR7 search by city/area/pin | `NgoServlet /browse`, `ListingDAO.findAvailable` |
| FR8 quantity, details, time remaining | `ngo/browse.jsp`, `Listing.remaining()` |
| FR9 accept + schedule pickup | `ListingDAO.accept` (atomic) |
| FR10 pickup quality check, complete | `NgoServlet /complete`, `ListingDAO.complete/rejectUnsafe` |
| FR12 verify / reject NGOs | `AdminServlet /ngo-verify`, `UserDAO.verifyNgo` |
| FR13 view / block / remove users | `AdminServlet`, `UserDAO.block/unblock/remove` |
| FR14, FR15 all listings, overall dashboard | `admin/listings.jsp`, `admin/dashboard.jsp` |
| FR16 auto-expire | `AppInit` scheduler (every 60 s) **and** `expireOverdue()` before every list query |
| FR17 no double acceptance | conditional `UPDATE … WHERE status='Available'` in one transaction + `UNIQUE(listing_id)` on `donations` |
| FR18 pickup before expiry | form `max`, servlet check, and SQL predicate `expiry_time > pickup` |
| NFR security | salted+iterated SHA-256, PreparedStatement everywhere, output escaping (`Web.h`), CSRF token, session-id rotation on login, role filter, login throttle |
| NFR privacy | exact address and phones shown only after acceptance |
| NFR performance | pooled connections, indexes on `(status, expiry_time)` and `(city, area, pincode)` |

## 4. Design decisions & deliberate differences from the synopsis
* **`donor_id` / `ngo_id` = `users.user_id`.** `donor_details` and `ngo_details` are keyed by `user_id` (one-to-one) instead of carrying their own surrogate id; this removes a join and keeps 3NF.
* **Admin is seeded at start-up**, because a password hash needs a runtime salt.
* **NGO states.** `users.status`: `Pending → Active` (verified) or `Rejected`; any user can be `Blocked`.
* **Extra actions beyond the synopsis:** NGO *withdraw* (food returns to Available) and *reject unsafe food at pickup*.
* **Meals estimate:** 1 serving = 1 meal; 1 kg ≈ 4 meals (stated assumption; change in `StatsDAO`).
* **Timezone:** expiry comparisons use server-local time, so the server must run in the users' timezone (`Asia/Kolkata`; preconfigured in the Dockerfile).
* **No GPS/maps, payments or delivery** — as in the synopsis' out-of-scope list.
* **Views use scriptlets + a single `h()` escaping helper** instead of JSTL, to keep the dependency list to the three libraries the synopsis names. Migrating to JSTL/EL is a good cleanup if your guide prefers it.

## 5. Known limitations / future scope
SMS/e-mail alerts (e.g. notify NGOs of new food in their pin code), Google-Maps distance search, volunteer delivery, password reset by e-mail, rate limiting at the proxy, multi-language UI (Marathi/Hindi), PWA/mobile app, analytics on wastage patterns. The login throttle is in-memory (resets on restart, per-instance).

## 6. Viva cheat-sheet
* *Why a conditional UPDATE for accept?* Two NGOs clicking together: only one UPDATE can change `Available→Accepted`; the other gets 0 rows. No locks, no race.
* *How is SQL injection prevented?* PreparedStatement only; dynamic parts (the stats scope column) are internal constants.
* *How is XSS prevented?* All output goes through `Web.h()`.
* *Why CSRF tokens?* Session cookies are sent automatically; the token proves the form came from our page.
* *How does expiry work if no one opens the site?* Scheduled job every minute + on-demand check before each query.
