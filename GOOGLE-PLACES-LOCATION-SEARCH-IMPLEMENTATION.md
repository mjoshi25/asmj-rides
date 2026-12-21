# ASMJ Rides — Google Places Location Search

## Customer-facing behavior
- Public homepage, logged-in customer page and dedicated rental search now use Google Places Autocomplete for pickup and destination.
- Customers type a place, street, locality, landmark or building and choose a Google suggestion. They do not need to click the map.
- On selection, the app stores the formatted place address, coordinates and the matching configured ASMJ Rides service-city ID.
- A live Google map shows pickup (P) and destination (D) markers. Once both are selected, Google Maps requests a driving route and displays road distance and estimated travel time.
- Search is blocked until both places are selected from Google suggestions and mapped to configured service cities.
- Pickup date and time remain the other two visible search fields.
- Full street pickup/drop addresses continue to be collected in the vehicle booking request after vehicle selection.

## Backend changes
- Rental search page now receives the configured Google Maps browser key.
- Rental search POST accepts and preserves selected formatted pickup/drop addresses for the results page.
- Existing service-city/vehicle PIN route eligibility, date availability, booking endpoints and fare rules remain unchanged.
- Public and customer search continue using the existing `/vehicles/search` handler, which already accepts optional pickupAddress/dropAddress.

## Google Cloud configuration
The browser key must allow:
- Maps JavaScript API
- Places API (New) / Places library access
- Directions API (Legacy) for the browser-side DirectionsService route line, if route drawing is required.

Keep the browser key restricted to the production website referrers. Keep the server-side Routes API key private in Render environment variables. No API key values are included in this source ZIP.

## Verification performed
- HTML parser checks on modified templates.
- Form open/close balance and unique ID checks.
- Node syntax checks for all inline JavaScript and the shared Places script.
- Checked that every form data attribute points to an existing element.
- ZIP integrity.

## Not performed
- Maven compile/tests (Maven is not installed in this environment).
- Live Google Places / Maps / Directions requests, because production Google Cloud permissions and browser session are not available here.
- Production end-to-end vehicle search and booking.
