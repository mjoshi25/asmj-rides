# ASMJ Rides

ASMJ Rides is a vehicle-rental marketplace for customers, vehicle owners/fleet owners, assigned drivers, travel agents and administrators.

## Technology stack

- Java 17
- Spring Boot 3.x and Spring MVC
- Thymeleaf templates with responsive CSS and JavaScript
- Spring Security with role-based access
- MongoDB Atlas
- Cloudinary for managed image/document uploads
- Google Maps Platform / Places for location search and route previews
- Docker and Render deployment

## Main capabilities

### Customer experience
- Search for vehicles by pickup, destination, date, time and journey type.
- Review vehicle options and estimated fares before requesting a booking.
- Submit pickup/drop addresses and optional booking notes.
- View booking status, provider-confirmed fare and trip details.
- Select eligible festive coupons when the vehicle's associated provider has accepted the campaign.
- Review notifications, support conversations and account settings.

### Provider and partner experience
- Vehicle-owner/fleet dashboard for vehicle registration and management.
- Assigned-driver rental workflow and trip/booking responses.
- Travel-agent access to vehicles through authorized associations.
- Provider-created discount vouchers and admin festive-campaign invitations.
- Provider acceptance/decline of campaigns; accepted campaigns can become eligible for associated vehicles subject to campaign rules.

### Administration
- Admin control center for users, partners, vehicles and ride operations.
- Vehicle association dashboard showing registered vehicles, fleet owners, assigned drivers and authorized agents.
- Festive coupon campaign creation, provider invitations and campaign status controls.
- Fare, finance, commission, document review, support and operational management.

### Experience and accessibility
- Shared responsive visual system for landing, customer, provider and admin pages.
- Mobile navigation and touch-friendly form controls.
- Landing-page journey animation and a subtle left-to-right vehicle motion lane on authenticated portal pages.
- Motion is disabled or reduced when the device requests reduced motion.

## Project layout

```text
pom.xml
Dockerfile
render.yaml
src/main/java/                 Spring Boot application and backend code
src/main/resources/templates/   Thymeleaf pages and fragments
src/main/resources/static/      CSS, JavaScript, images and public assets
```

## Requirements

- JDK 17
- Maven 3.9 or later
- MongoDB Atlas database (or a compatible MongoDB instance)
- Cloudinary account for upload features
- Google Maps browser key for Places autocomplete and map/route previews

## Configuration

Configure secrets as environment variables. Do not commit real credentials, production database URIs, API secrets, customer data or `.env` files.

| Variable | Purpose |
|---|---|
| `MONGODB_URI` | MongoDB connection URI, including database name |
| `SPRING_PROFILES_ACTIVE` | Use `prod` for production deployment |
| `ADMIN_USERNAME` | Initial administrator email/username |
| `ADMIN_PASSWORD` | Initial administrator password; use a strong unique value |
| `SESSION_COOKIE_SECURE` | Set `true` when serving over HTTPS |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name |
| `CLOUDINARY_API_KEY` | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret |
| `UPLOAD_MAX_BYTES` | Upload size limit in bytes (example: `8388608`) |
| `GOOGLE_MAPS_BROWSER_KEY` | Browser key for Google Maps/Places features |

The application may use additional optional environment variables depending on enabled integrations and deployment configuration. Keep all secrets in Render's environment settings, not in source control.

## Run locally

Windows PowerShell example:

```powershell
$env:MONGODB_URI = "mongodb://localhost:27017/asmj_ride"
$env:ADMIN_USERNAME = "admin@localhost.test"
$env:ADMIN_PASSWORD = "Use-A-Unique-Password-123!"
$env:GOOGLE_MAPS_BROWSER_KEY = "YOUR_RESTRICTED_BROWSER_KEY"
mvn clean package
mvn spring-boot:run
```

Open the local URL printed by Spring Boot (typically `http://localhost:8080`). A Google Maps browser key is required for Google Places autocomplete and live route previews; other application pages can be explored without it, subject to configured backend services.

## Deploy to Render

1. Create a MongoDB Atlas database and a least-privilege application database user.
2. Push the contents of this project folder to a dedicated GitHub repository. Keep `pom.xml`, `Dockerfile`, `render.yaml` and `src/` at the repository root.
3. In Render, create a Blueprint/web service from the repository and allow it to use the included deployment configuration.
4. Set the required environment variables in Render, including `MONGODB_URI`, admin credentials, Cloudinary credentials and the restricted Google Maps browser key.
5. Deploy and inspect the build/runtime logs. Confirm the configured health endpoint reports healthy before testing user workflows.
6. Test authentication, customer search, provider booking responses, coupon acceptance/eligibility and admin dashboards in the deployed environment.

For MongoDB Atlas network access, prefer fixed-egress or private networking where available. If a broad temporary allow-list is used during initial setup, secure the database user and narrow the rule when possible.

## Release verification checklist

- [ ] Maven build completes successfully with the configured Java version.
- [ ] Application starts and connects to the intended MongoDB database.
- [ ] Customer, owner, driver, agent and admin sign-in routes work with their intended roles.
- [ ] Vehicle search, Places selection and route preview work with the production browser-key restrictions.
- [ ] Booking request, provider acceptance, quote confirmation and fare breakdown work end to end.
- [ ] Coupon invitations can be accepted/declined and only eligible vehicles display the campaign coupon.
- [ ] Vehicle association dashboard displays owner, assigned driver and authorized travel-agent relationships.
- [ ] Mobile navigation, forms, dashboards and booking screens are checked on real phones/tablets.
- [ ] Reduced-motion preference prevents continuous decorative animation.

## Important deployment notes

- Preserve the existing MongoDB database and production environment settings when deploying an update; do not replace production data with demo data.
- Review Render logs after deployment and verify the exact deployed commit/build.
- Google Maps browser keys must be restricted by allowed production HTTP referrers and only the required APIs.
- Never treat a successful frontend render as proof that a booking, payment, coupon or notification workflow has passed end-to-end testing.

## Consolidated fixes — 23 December 2026

- Coupon usage limits now count only bookings where a positive coupon discount was actually redeemed. Pending, cancelled, rejected, or otherwise non-discounted requests do not consume a customer's per-coupon allowance.
- The same per-customer redemption rule is used when coupons are listed and when a booking request is validated, reducing cases where a coupon is displayed but rejected at submission.
- Coupon validation errors now have a specific explanation on the rental-search page instead of a misleading generic location/date message.
- The public landing page now switches its hero, festive-offer, partner and footer actions based on authentication and role. Signed-in users are directed to their dashboard/bookings rather than shown guest Login/Register calls to action.
- The landing-page header remains on one row on wide desktop screens. At compact widths it uses the responsive menu, with the sign-out action aligned inside the menu.

### Verification status

Static source, template and stylesheet checks were performed for this release. Maven compilation, database-backed coupon tests, browser automation and live Render/mobile-device testing were not available in this environment; verify those after deployment.


## Rental fare consistency and driver start-time handling (23 Dec 2026)

- Customer, vehicle provider/fleet owner, and assigned driver views now show the same provider-confirmed fare breakdown: original quote, provider discount, coupon discount, and agreed customer payable. The route estimate is labelled indicative and is not confused with the accepted quote.
- Rental pickup-time comparisons use `Asia/Kolkata`, matching the India-local date/time values entered by customers and avoiding server-UTC timezone drift.
- A driver attempting to start before the scheduled pickup time receives a clear `early` message rather than the generic `start` error. The start action remains blocked until the scheduled pickup time.
- Driver workspace status/error notices and fare cards have responsive layout rules.

Verification in this source package: source assertions, HTML tokenization, CSS structure and ZIP integrity are checked. A Maven build and live Render/database/browser end-to-end test have not been run in this environment.


## Bills, invoices and payment-status visibility (23 December 2026)

- Added a role-filtered **Bills & invoices** page at `/bills` for customers, drivers, fleet owners, travel agents and administrators. It brings issued rental invoices and completed ride invoices into one place without exposing other users' bookings.
- Added payment-state labels that distinguish not-yet-due, payment due, payment reported/under review, disputed, cash to collect, UPI verification pending, paid/verified, rejected and refunded states.
- Rental payment transitions now retain an embedded audit history (`PENDING → REPORTED → VERIFIED` or `DISPUTED`) with actor, timestamp and note. Disputes require a reason.
- Rental invoice PDFs include payment method, reference, reported/verified timestamps, verifier and current payment status. Ride invoice PDFs include the associated payment record status.
- Added Bills & invoices navigation links to each authenticated role menu. Existing payment submission and verification workflows remain the source of truth; invoice issuance does not itself mark a payment as paid.

Verification for this update: ZIP integrity, source assertions, template tokenization and stylesheet checks were run. Maven compilation, MongoDB integration, payment-provider verification, and live browser/Render tests were not run in this environment.

## Location-aware dispatch groundwork

This release adds persisted driver GPS coordinates, reported accuracy, and update timestamps to the existing user record. Drivers can share an initial location before switching Online; the Online toggle now requires a location update from the last two minutes with reported accuracy of 100 metres or better. While Online, the driver console refreshes location while the page is visible. Location updates are also copied to active ride records for customer trip tracking. Browser geolocation requires HTTPS and explicit driver permission.

**Dispatch status:** This is the driver-location foundation only. Sequential provider invitation queues, server-side timeout scheduling, customer cancellation during dispatch, and customer confirmation of a provisional provider offer are not yet implemented or enabled. Existing booking notifications and booking acceptance remain unchanged in this release. Do not describe this release as the completed Option B dispatch engine.

## Fare agreement and invoice audit fields

Ride records now include separate fields for the initial system estimate (`estimatedFare`), latest provider offer (`offeredFare`), customer-approved amount (`agreedFare`), approved additional charges, approved discounts, fare mode, offer/agreement timestamps, and a fare-history audit list. The ride invoice PDF displays these values separately from the final payable amount and payment status. Existing records remain compatible because the new fields are optional/defaulted.

Note: these fields and invoice presentation prepare the ride model for negotiated fares. The sequential location-aware dispatch workflow must populate and enforce provider offers and customer approval before negotiated fare mode is enabled in production.

## Sequential dispatch configuration (implementation foundation)

The Admin Mobility Configuration page now persists the agreed dispatch policy in the `mobility_platform_config` MongoDB document:

- Provider action window: 30 minutes by default (Admin configurable).
- Overall customer search timeout: 30 minutes by default (independent Admin setting).
- Sequential provider invitation policy enabled by default.
- Pickup radius: 15 km default.
- Driver location freshness: 120 seconds default.
- Maximum accepted GPS accuracy error: 100 metres default.
- Fare mode: FIXED by default; provider negotiation remains disabled unless Admin selects NEGOTIABLE and enables counteroffers.

Bounds are validated server-side before saving. Existing driver location capture and online-availability checks remain in place. These settings establish the persisted policy/configuration layer; they do not by themselves activate the complete sequential dispatch lifecycle, timeout scheduler, customer progress screen, or GPS pickup-coordinate matching. Those runtime workflows must be integrated and tested before production dispatch is switched over.


## Seeded test fleet data (Admin controlled)

For a non-production test deployment, set `DEMO_SEED_ENABLED=true` and set `DEMO_SEED_PASSWORD` to a strong password of at least 12 characters. The seeder creates or repairs four fictional fleet-owner accounts, four fictional driver accounts, three sample customer accounts, and eight sample vehicles. All demo owner, driver and vehicle records are explicitly marked as seeded demo data. Existing demo account passwords are not reset on repeat runs, and records deliberately suspended by Admin remain suspended. The original five demo vehicle registration identifiers are reused so upgrading an existing test database does not create duplicate copies of those vehicles.

Demo sign-in emails are `demo.fleetowner1@example.invalid` through `demo.fleetowner4@example.invalid` and `demo.driver1@example.invalid` through `demo.driver4@example.invalid`; all use the configured `DEMO_SEED_PASSWORD`. These are fictional test accounts and must not be used as real customer identities.

Admin can manage these records at `/admin/demo-data`: activate or deactivate individual seeded accounts and vehicles, or use the bulk controls to deactivate/reactivate all seeded records. Deactivation suspends accounts and blocks vehicles without deleting their records. Real accounts and vehicles are not affected. Drivers must still sign in and share a current device location to qualify for location-aware dispatch; the seeder does not fabricate GPS coordinates. Disable `DEMO_SEED_ENABLED` after initial test setup if you do not want the seeder to run on subsequent application starts.


## Password recovery and driver payment evidence

- Public `/forgot-password` creates an Admin-assisted request. Admin verifies identity outside the application and issues a single-use 6-digit code at `/admin/password-resets`.
- Codes expire after 30 minutes and lock after five incorrect attempts. Requesting again invalidates an outstanding code. Passwords require 8–128 characters.
- Existing authenticated sessions are invalidated on their next request after a password change. Users can also change their password in `/account`.
- This is manual delivery: no email/SMS provider is configured. There is no rate limiter for public requests; configure gateway-level rate limiting before production.
- Drivers can view rental payment method, reference, customer note, reported time, amount and authorized proof link from Driver Rentals. Payment verification remains with the provider.
- Existing payment evidence is visible only if its Cloudinary asset is present and delivery is configured. Historical records are not backfilled.
- Browser favicon uses the existing ASMJ Ride mark.

## Rental payment review on Payments

The Payments page reads rental payment details directly from the existing RentalBooking records, not from ride PaymentRecord records. Issued rental invoices are visible to the customer, assigned driver, fleet owner, managing agent and Admin according to account access. Only Admin, the vehicle owner or an authorized managing agent can verify or dispute a reported rental payment. Assigned drivers can view evidence but cannot mark a fleet-owned rental as paid unless they also own the vehicle. An individual driver who owns the vehicle can verify their own rental. Existing rental records require no migration. Payment proof requires a valid stored Cloudinary asset; missing evidence cannot be reconstructed. Verification uses a conditional MongoDB update to avoid duplicate reviews. Live MongoDB, Cloudinary, browser and Maven testing have not been performed in this environment.
