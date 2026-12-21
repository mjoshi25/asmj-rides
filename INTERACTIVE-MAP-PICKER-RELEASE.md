# Interactive pickup and destination map picker

This release upgrades the public landing-page route preview into an interactive location picker.

## User flow
1. Choose **Pickup** and click a point on the map.
2. The browser reverse-geocodes the point and matches it to an active ASMJ service city.
3. Choose **Destination** and click a point on the map.
4. The map displays separate pickup/destination markers and draws the driving route.
5. The exact reverse-geocoded pickup and destination addresses are carried into the vehicle search results and saved on the rental booking.
6. The route estimate uses those exact selected addresses when supplied; city-based estimate is retained as a fallback.

## Google Cloud APIs
Enable billing and these APIs in the same Google Cloud project as the browser key:
- Maps JavaScript API
- Geocoding API (for reverse geocoding map clicks)
- Directions API (for drawing the browser route)

The server-side `GOOGLE_ROUTES_API_KEY` must have Routes API enabled. Keep it server-side. Restrict the browser key by website referrer and API allow-list; restrict the server key to Routes API and server usage where supported.

## Scope and constraints
- Map clicks are accepted only when reverse geocoding resolves to one of the active service cities configured in ASMJ Rides. This prevents searching outside the configured operating area.
- Vehicle availability remains matched against the platform's configured city/PIN service coverage and provider route permissions. Exact clicked addresses are retained as booking pickup/drop instructions and are used for the route/fare estimate, but they do not bypass provider coverage rules.
- If the browser key, Geocoding API, billing, or referrer restrictions are misconfigured, the map picker cannot reverse-geocode the clicked location. The user can still use the city dropdowns.
