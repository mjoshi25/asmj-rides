# ASMJ Ride — Combined release changes

This release is based on the earlier Phase 5–8 / Next Release project archive and retains its existing Spring Boot, Thymeleaf, MongoDB, Cloudinary, manual mobile-verification, payments, support, and round-trip flows.

## Vehicle service coverage

- Vehicles now persist multiple permitted pickup city/PIN combinations.
- Vehicles now persist multiple permitted drop-off city/PIN combinations.
- Vehicle owners can explicitly configure permitted city-to-city route pairs.
- One-way and round-trip support are separate vehicle settings. Round-trip search requires the reverse route and both endpoints to be configured for pickup and drop-off.
- Fleet owners can configure coverage while adding/editing a vehicle. Admins can configure it from Admin → Uploads → vehicle coverage.
- Changing coverage returns the vehicle to PENDING for re-approval.

## Customer vehicle search and booking

Search requires category, pickup city/PIN, destination city/PIN, journey type and travel time. Results exclude vehicles that are not approved, operationally active, photo/document verified, route-covered, owner-approved/mobile-verified, or free for the selected journey window. Assigned-driver availability is checked; fleet-owner vehicles with no free assigned driver can still be shown as awaiting fleet-owner driver assignment.

The booking endpoint revalidates the selected vehicle. A MongoDB per-vehicle lock is acquired during customer booking and driver/fleet/admin assignment, then availability is rechecked while the lock is held. The saved requested vehicle ID is retained so later assignment must use the vehicle the customer selected.

## Demo seed

Optional seed creates 2 fleet owners, 4 drivers, 3 customers and 5 approved vehicles, with verified fictional sample partner documents, vehicle illustrations, RC/insurance sample PDFs, service locations and clearly labelled sample route distances. Demo seeding is disabled by default. It requires `DEMO_SEED_ENABLED=true` and `DEMO_SEED_PASSWORD` (at least 12 characters). Never enable it on the production database.

All sample PDFs are watermarked and explicitly state that they are not valid government, identity, registration, licence or insurance documents. Sample road distances are approximate placeholders and must be replaced with verified values before production use.

## Admin review

The previous release's individual partner-document and vehicle-photo/document review controls are retained. Rejection requires an admin reason. Vehicle approval requires a verified photo, verified RC and insurance, and configured route coverage.

## Validation performed for this archive

- ZIP integrity check
- POM XML and Render YAML parsing
- HTML parse for all templates, viewport declarations and nested forms
- Inline JavaScript syntax checks with Node
- Java delimiter scan and compiler parser scan for syntax diagnostics
- Demo PDF signatures, SVG XML and seed asset-reference checks

A full Maven build, MongoDB integration test and live Render/browser test have not been run in this environment. Render's Docker build stage runs Maven during deployment.

## Fleet driver management and driver-confirmed dispatch (2026-11-08)
- Added fleet-owner self-driver mode using the existing fleet-owner account. Enabling it requires an approved account, verified mobile and an admin-verified driving licence; the fleet owner can use their own approved fleet vehicles from the driver dashboard.
- Added fleet-owner creation of driver accounts. Created drivers remain unavailable until manual mobile verification, required document verification and admin approval are complete.
- Added mobile-number search for existing approved, mobile-verified, unlinked platform drivers. Fleet owners can request association; the driver must explicitly accept or decline before being linked.
- Added mobile-number filtering to outward and return driver dropdowns and displays driver mobile numbers in options.
- Fleet-owner outward ride assignment now enters ASSIGNED and notifies the driver. The driver must accept or decline; customer assignment notification is sent only after acceptance. Declining releases the assignment back to REQUESTED.
- Added starting and ending odometer capture for outward and return legs. Actual distance is derived from ending minus starting KM and is used for fare calculation.
- Added assignment-response authorization for drivers and enabled fleet-owner driver mode routes only for fleet owners who explicitly enabled the mode.
- Applied the same explicit accept/decline confirmation to fleet-owner return-leg assignments; declined return assignments are released for reassignment.

## Admin-configurable document requirements (November 2026)
- Added a MongoDB-backed document requirement configuration for drivers, fleet owners, customers and vehicles.
- Added `/admin/document-requirements` with separate save controls for each role/category.
- Approval checks now use configured mandatory documents and require their verification; optional documents do not block approval.
- Vehicle search and fleet assignment document checks now use the same vehicle requirements, while keeping the existing verified vehicle-photo requirement intact.
- Customer document upload is available for identity and address proof when the administrator enables those requirements.
- Rejected optional documents do not automatically reset account/vehicle approval; rejected mandatory documents do.
- Defaults preserve the existing rules: driver identity + driving licence; fleet-owner identity + business registration; vehicle photo + RC + insurance; no mandatory customer documents.
- Existing approved accounts are not automatically downgraded when an administrator changes requirements; new approval decisions enforce the current configuration.

## Document Master enhancement (2026-11-08)
- Added configurable document definitions for DRIVER, FLEET_OWNER, CUSTOMER and VEHICLE.
- Admin can add custom document types, edit display names/descriptions, set mandatory/optional and expiry-date rules, enable/disable types, and delete custom types.
- Built-in document codes are protected from permanent deletion; disable them instead.
- Upload dropdowns for partner, customer and vehicle documents now use active configured document definitions.
- Server-side upload validation rejects inactive/unknown document types and enforces configured future expiry dates.
- Approval continues to require verification only for active mandatory document types; vehicle photo verification remains mandatory.
- Existing legacy mandatoryByRole configuration is migrated into document definitions on first load.
- Document requirement updates retain the latest 100 admin change entries.
- Existing uploaded document metadata is retained when a custom type is deleted.


## Phase 16B–16E – Rental marketplace workflow
- Added customer route/date/mode vehicle search and booking requests.
- Added provider acceptance/decline, quoted fare, driver assignment/reassignment and in-app notifications.
- Added driver acceptance, journey start/end odometer capture and invoice issue.
- Added provider-managed self-drive closure, customer invoice view, direct payment reporting and provider verification/dispute, plus vehicle/provider/driver reviews.
- Added per-vehicle provider payment instructions, snapshotted on booking acceptance.
- Preserved legacy RideBooking collection and direct-to-provider rental payment model.
- See `PHASE-16B-16E-RENTAL-WORKFLOW.md` for limitations and validation requirements.

## Release 1 – Centralized Admin Management (2026-12-21)
- Added `/admin/management` as a centralized platform console for account search/filtering, fleet/owner/agency/driver counts, vehicle inventory, recent rental booking oversight and admin action history.
- Added account detail pages showing account identity/status/roles, linked owned or managed vehicles, fleet-associated drivers, travel agency profile details, rental booking history and legacy ride records.
- Added Admin controls for account status, additional role grants/revocations, driver availability, driver-to-fleet association, vehicle-to-driver assignment, vehicle approval/operational status and rental booking status overrides.
- Added a MongoDB-backed `adminAuditLogs` collection recording the actor, action, target, details and timestamp for changes made through the new console.
- Retained the existing user, vehicle, rental booking and legacy ride collections without destructive migration.
- Approval of users and vehicles remains gated by configured document verification. Rental completion requires verified payment; cancellation of a payment-verified booking is blocked until a refund workflow exists.
- Validation performed: source-level Java syntax scan found no parser errors; `pom.xml` XML parsed; new HTML form tags and key management guard checks passed. Maven build, Thymeleaf runtime rendering, MongoDB integration and end-to-end workflows remain unverified because Maven/dependency artifacts and a connected test database were not available in this environment.

## Release 2 – Rental Finance and Commission Ledger (2026-12-21)
- Added an Admin-only rental finance dashboard with booking search, payment verification visibility, assessed commission outstanding, and commission collected totals.
- Added configurable percentage plus fixed-per-booking platform commission policy. Policy changes affect future assessments only.
- Added explicit, one-time commission assessment for rental bookings whose provider-confirmed payment is VERIFIED and booking status is COMPLETED. Assessment snapshots the rate and fixed fee on the booking.
- Added an Admin collection-record workflow requiring a payment reference; collected amounts and actor/timestamp are stored on the booking.
- Added audit-log entries for commission policy changes, assessments and collection records.
- Preserved direct customer-to-provider rental payment flow; this release records the platform commission receivable and its collection rather than collecting customer rental payments centrally.
- Legacy ride payment records and existing rental booking documents remain compatible; new commission fields are optional and default to NOT_ASSESSED.
- Validation status: pending automated compile, template parsing and MongoDB/browser tests.

## Route-based vehicle search, map preview and odometer fare release

- Replaced the public landing hero with a responsive vehicle-search experience using active service cities, pickup/return date and time, and one-way/round-trip selection.
- Added public vehicle availability search that respects approved listing status, owner city/PIN coverage, route permissions, operational state and booking overlaps. Booking still requires a signed-in customer.
- Added Google Routes API server-side estimate endpoint for road distance and travel duration; added Google Maps JavaScript route preview on the landing page.
- Legacy ride estimates now use Google Routes as a fallback when no Admin-configured route distance exists. Legacy driver final fare continues to use actual odometer distance.
- Added separate Admin-controlled rental base fare, per-kilometre rate, minimum fare and included kilometres under Admin → Fare & pricing rules.
- Rental booking stores route distance and indicative fare when Google Routes is configured. Provider acceptance snapshots the accepted fare baseline and pricing values.
- With-driver rental final fare now reconciles the driver's starting and ending odometer readings against the agreed per-kilometre rate. The pricing snapshot is retained with the booking so later Admin price changes do not rewrite an existing booking's calculation.
- Updated customer, provider and driver rental pages to display estimate, actual distance and final invoice details.
- Added `PHASE-ROUTE-BASED-SEARCH-AND-FARE.md` with API key setup, pricing and compatibility notes.

## Customer booking map visibility fix (2026-12-21)
- Added Google Maps browser-key binding to the authenticated customer booking page.
- Added an interactive Google driving-route map to `/customer`, refreshed from pickup/drop-off city, PIN and address fields.
- Added visible diagnostics for missing browser key and Maps authorization/routing failures.
- Kept the existing ride fare calculation path; Google Routes API road distance feeds the existing ride fare rules.
- Added `CUSTOMER-BOOKING-MAP-FIX.md` with Render and Google Cloud configuration requirements.


## Render startup fix – duplicate ride review mapping (2026-12-22)

- Removed the legacy `POST /rides/{id}/review` handler from `SupportController`.
- Kept `InvoiceReviewController` as the single authoritative ride-review endpoint.
- The retained handler requires a completed journey and verified payment, prevents duplicate reviews, stores separate driver and vehicle ratings, and notifies admin and the assigned driver.
- Support tickets, SOS and complaint endpoints remain in `SupportController`.
