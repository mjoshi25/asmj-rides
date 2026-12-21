# ASMJ Rides — Route-based vehicle search and fare reconciliation

## Included in this release

- Public landing page redesigned around a vehicle availability search.
- Pickup and destination city selectors sourced from active Admin service-city records.
- Pickup and return date/time, one-way/round-trip selection, and with-driver rental search.
- Public availability results filtered against approved vehicles, provider city/PIN coverage, route permissions, vehicle operational status, and booking overlaps.
- Google Routes API-backed road-distance and travel-time estimate endpoint.
- Google Maps JavaScript route preview on the landing page.
- Indicative rental fare displayed from the configured rental base fare, per-kilometre rate, included kilometres, and minimum fare.
- Existing legacy ride estimate now falls back to Google Routes when no Admin-configured route distance exists. Existing driver odometer final-fare calculation remains in place.
- Rental booking stores the estimated road distance and estimated fare when Routes API is configured.
- When the provider accepts a quote, the app snapshots the agreed per-kilometre rate and a base-fare component derived from that accepted quote and estimated distance.
- For with-driver rentals, driver start/end odometer readings determine actual distance. Final invoice is recalculated as the saved base component plus actual billable kilometres multiplied by the saved per-kilometre rate, subject to the configured minimum fare.
- Customer, provider and driver pages display route estimate, odometer distance and final invoice details where available.
- Legacy rental records without route estimate/rate snapshots remain compatible: their final amount continues to use the existing accepted quote.

## Render environment variables

Configure the following on the ASMJ Rides Render service:

| Variable | Purpose |
|---|---|
| `GOOGLE_MAPS_BROWSER_KEY` | Browser map display. Restrict by production HTTP referrers. |
| `GOOGLE_ROUTES_API_KEY` | Server-side route distance/time and trusted fare estimate. Never expose this key in browser code. |
Rental base fare, per-kilometre rate, minimum fare and included kilometres are configured by Super Admin under **Admin → Fare & pricing rules → Vehicle rental marketplace pricing**. Defaults for a new fare-rule document are ₹300 base, ₹15/km, ₹300 minimum and 0 included kilometres.

Enable Google Maps JavaScript API and Directions API for the browser key. Enable Routes API for the server key. Use separate keys and restrict each key to its required APIs. The server key should be stored only as a Render environment variable.

## Fare calculation

Initial estimate:

`max(Admin minimum fare, Admin base fare + max(0, estimated km - Admin included km) × Admin per-km rate)`

At provider acceptance, the accepted quote is used as the fare baseline and the per-km rate/included-km values are snapshotted. The saved base component is derived so that the accepted quote remains the baseline at the estimated distance.

Final with-driver fare:

`max(minimum fare, saved base component + max(0, actual odometer km - included km snapshot) × saved per-km rate)`

`actual odometer km = ending odometer - starting odometer`

The customer sees the estimate before booking and the provider's accepted quote before the trip. Any difference due to actual distance is reflected in the final invoice.

## Compatibility and verification notes

- Existing MongoDB documents are not migrated or overwritten; new fields are optional and old records use their existing quote-based fallback.
- Existing Admin route-distance configuration remains preferred for legacy rides; Google Routes is used as a fallback.
- Vehicle availability still depends on the owner's configured service-city/PIN coverage and allowed route permissions. A Google route alone does not make an unapproved or uncovered vehicle bookable.
- If Google keys are not configured or the API is unavailable, the map/distance/fare preview reports that it is unavailable; it does not invent a distance. Vehicle availability search can still run, and providers can continue to quote manually.
- Build and live Google Maps/MongoDB integration tests must be run after configuring the keys and deploying. This working environment did not include Maven or Docker, so no successful Maven build or live map/API test is claimed for this ZIP.
