# ASMJ Rides — Preserve vehicle search through sign-in

## Problem
An anonymous visitor could search vehicles and see results, but the "Sign in to book" link sent them to the generic login page. The application then forced every successful login to `/dashboard`, discarding the visible search-results flow. The search form on the customer portal therefore appeared empty after authentication.

## Fix
- Save pickup/drop service-city IDs, date/time range, journey type, rental mode and search addresses in the existing HTTP session when `/vehicles/search` is submitted.
- Change the anonymous vehicle-card action to `/rentals/resume-search?vehicleId=...`, a customer-protected endpoint.
- The protected endpoint naturally invokes Spring Security's saved-request login flow; after successful login the customer returns to the resume endpoint.
- Re-run the saved search using the session values and render the same available-vehicle results.
- Preserve the chosen vehicle ID in the return URL and scroll/highlight that vehicle after login.
- Change Spring Security's `defaultSuccessUrl` to honor a saved request, while retaining `/dashboard` as the normal fallback when there is no saved request.
- Keep the full pickup/drop street-address fields on the selected vehicle booking form, shown after sign-in.

## API and data
- No Google API or key changes.
- No new database fields or schema migration.
- Uses the existing HTTP session and existing vehicle search logic.
- Existing `/rentals/book` endpoint and booking validation remain unchanged.

## Verification
- Source-level checks and template/route consistency checks performed.
- Maven build and live authentication/booking flow not executed in this environment; deploy and verify using a customer test account.
