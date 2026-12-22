# ASMJ Rides — Festive coupon campaigns

## Included
- Admin campaign creation at `/admin/rental-coupons`.
- Percentage/fixed discounts, minimum booking amount, optional maximum discount cap, start/end date, campaign redemption limit and per-customer limit.
- Campaign invitations are sent to approved owner, travel-agent and assigned-driver accounts linked to approved active vehicles.
- Provider invitation actions at `/rentals/vouchers`: agree or decline.
- Existing provider-created vouchers remain available and are not removed.
- Customer dashboard (`/customer`) displays active/upcoming admin campaigns once at least one participating provider has accepted.
- Both public homepage search results and logged-in rental search results populate coupon choices per vehicle, based on owner/agent/assigned-driver acceptance.
- Booking submission revalidates campaign status, dates, vehicle scope, provider acceptance, redemption limits and per-customer limits on the server.
- Booking quote acceptance calculates the actual coupon discount against the provider-confirmed amount; the booking page shows provider discount, coupon discount and payable amount separately.
- Results page shows an estimated coupon savings preview against the indicative route fare.
- Admin can pause, resume or disable campaigns.
- No additional Google Maps / Places API key is required.

## Participation rule
A campaign is eligible for a vehicle when the vehicle owner, managing travel agent, or assigned driver has accepted the campaign. A decline by one invited provider does not override a separate acceptance by another linked provider.

## Verification completed
- HTML tokenization checks passed for the seven modified templates.
- Node syntax check passed for the booking results coupon-preview script.
- Source-level checks passed for admin campaign creation/status endpoints, provider response endpoint, customer dashboard feed, per-vehicle coupon population and server-side booking validation. Java source parsing produced no syntax diagnostics; full type-check/build could not complete without Spring dependencies.
- ZIP archive integrity is checked after packaging.

## Not verified in this environment
- Maven/Spring Boot compilation and automated integration tests were not run because Maven and the Maven wrapper are not available in this environment.
- No live Render deployment or browser/database end-to-end test was performed.
