# Manual pickup and destination address search

This update adds manual address/landmark search to both the public landing-page map and authenticated customer booking map.

## Public landing page
- Separate pickup and destination search inputs are shown above the interactive map.
- Users can enter a street, locality, landmark, airport, or city and press Find, or press Enter.
- The Geocoding API resolves the typed address. The result must match an active ASMJ Rides service city.
- A P or D marker is placed, the map zooms to the selected point, and route/fare preview is refreshed.
- Map clicking remains available as an alternative.

## Customer booking page
- Separate pickup and destination address/landmark search inputs are displayed above the map.
- Search results populate the booking address, match the active service city, and select the returned PIN code when that PIN is configured for the city.
- If the returned PIN is not configured, the customer must choose an available PIN manually.
- Map clicking remains available; the first unset journey endpoint is selected first, then the other endpoint.
- Route preview uses selected marker coordinates when present.

## Google Cloud requirements
- Maps JavaScript API
- Geocoding API
- Directions API
- Billing enabled and browser key restricted to the production website referrer.

The server-side Routes API key remains separate and must never be exposed to browser code.
