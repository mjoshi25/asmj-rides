# ASMJ Rides — Simplified Vehicle Search & Booking

## Agreed customer flow

1. Search using pickup location, drop location, pickup date and pickup time only.
2. Select an available vehicle.
3. Enter the complete pickup address and complete drop address, including house/building, street, landmark and PIN code.
4. Submit a booking request to the vehicle owner/fleet partner.

## Implemented

- Public homepage search now has four visible fields: pickup location, drop location, pickup date and pickup time.
- Locations are searchable using a datalist of active configured service cities. The matching service-city IDs are submitted to the existing availability search.
- Journey is set to one-way and rental mode is set to with-driver for this simplified flow.
- An internal four-hour availability window is generated from the chosen pickup date/time to satisfy the existing backend availability contract; it is not shown as a customer-selected return time.
- The public homepage map and route-preview section have been removed from the search flow.
- `/rentals/search` uses the same four-field search experience.
- `/rentals/search` backend now accepts service-city IDs, checks each approved vehicle's supported pickup/drop PIN combinations and returns the vehicle-specific route keys for booking.
- Vehicle results collect complete pickup and drop addresses only after the customer chooses a vehicle.
- The logged-in `/customer` page now puts the same vehicle search first. The legacy immediate/local ride form remains available in a collapsed section to avoid removing existing functionality.
- Existing `/vehicles/search`, `/rentals/book`, fare estimation, voucher validation, booking persistence, owner notification and security checks are retained.

## Verification performed

- ZIP integrity.
- HTML parser checks on modified templates.
- Balanced form and details tags.
- Duplicate HTML ID checks.
- Node syntax checks for inline JavaScript.
- Checked the search form request field names against the controller signatures.

## Not performed

- Maven compilation/tests (Maven is not installed in this environment).
- Live Render/Google Maps/Places tests.
- End-to-end availability and booking against production MongoDB.
