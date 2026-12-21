# Customer Booking Map Fix

## What changed

- Added the Google Maps browser key to the authenticated `/customer` page model.
- Added an embedded route map to the customer ride-booking form.
- The map draws a driving route after pickup and destination city/PIN codes are selected; address/landmark edits refresh the route.
- Shows route distance and duration from the map preview, and actionable messages for missing keys or Google Maps authorization/routing errors.
- Retained the existing `/rides/estimate` endpoint and its fare-rule calculation. It already uses Google Routes API when no Admin-configured route exists, so the customer estimate remains based on the ride fare rules rather than rental-marketplace pricing.
- Replaced the stale booking-page note that claimed a maps provider was not connected.

## Render configuration

Set these environment variables on the ASMJ Rides web service:

- `GOOGLE_MAPS_BROWSER_KEY`: browser key used by Maps JavaScript API and the Directions service on `/customer` and the public landing page.
- `GOOGLE_ROUTES_API_KEY`: server-side key used by Google Routes API for authoritative road-distance estimates.

Enable billing and the following APIs in the Google Cloud project:

- Maps JavaScript API
- Directions API (for the browser map route renderer)
- Routes API (for server-side distance/fare estimation)

Restrict the browser key to the production website HTTP referrers and the browser APIs above. Restrict the server key to Routes API and keep it only in Render environment variables; do not put it in HTML or JavaScript.

After setting the key, redeploy/restart the Render service. If the key is absent, the booking page now displays a clear configuration message rather than silently showing no map.

## Verification performed

- Extracted inline JavaScript blocks from `customer.html` and ran `node --check` successfully.
- Reviewed the customer controller model binding and Thymeleaf map-script conditions.
- Maven compilation and live Google Maps/browser verification were not run in this environment.
