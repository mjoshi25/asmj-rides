# ASMJ Rides — Live Address Suggestions Fix

This release replaces the previous click-only geocoder experience with live Google Places Autocomplete (New) suggestions on both:
- Public landing page (`/`)
- Authenticated customer booking page (`/customer`)

Customers can type at least three characters and choose a suggested street address, landmark, or business. Selecting a result fetches its address components and coordinates, validates it against active ASMJ Rides service cities, places the pickup/destination marker, and refreshes the route estimate. Existing Find buttons remain as full-address Geocoding API fallbacks. Map-click selection remains available.

## Google Cloud setup
Enable these APIs for the appropriate keys/project:
- Maps JavaScript API
- Places API (New) — live suggestions
- Geocoding API — Find-button fallback and reverse geocoding for map clicks
- Directions API — browser map route drawing
- Routes API — server-side distance/duration/fare estimate

Browser key:
- Set `GOOGLE_MAPS_BROWSER_KEY` in Render.
- Restrict HTTP referrers to `https://rides.asmj.co.in/*` (and any other real production hostnames used).
- Restrict API access to Maps JavaScript API, Places API (New), Geocoding API and Directions API.

Server key:
- Keep `GOOGLE_ROUTES_API_KEY` server-side only.
- Restrict it to Routes API.
- Never put this key in HTML or JavaScript.

## Expected behavior
1. Type at least three characters into Pickup or Destination.
2. Google suggestions appear below the input.
3. Choose a suggestion to set the location and marker.
4. Choose the other location; the route and estimate refresh.
5. A location outside active ASMJ service cities is rejected with an explanatory message.

## Verification
- Inline JavaScript syntax checked with Node.js.
- ZIP integrity checked after packaging.
- Live Google API requests, Maven build, and browser end-to-end tests still require deployment credentials/environment and remain unverified here.
