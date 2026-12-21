# ASMJ Rides — Vehicle Search & Booking UI Rebuild

Baseline: user-uploaded `asmj-rides-customer-location-selection-complete-fix(1).zip`.

## Updated customer journeys

### Public landing page
- Moved pickup and destination address search into the primary journey search card.
- Kept service-city selectors as a reliable fallback and source of availability constraints.
- Added with-driver/self-drive selection to the public search form.
- Added a working pickup/destination city swap control.
- Kept the route map, markers, route estimate and available-vehicle CTA.
- Improved service-city matching by inspecting all Google address-component types instead of only the first type.
- Added a fallback for a Places details request failure: if the suggestion text includes a configured service city, retain the address and continue with the configured city route estimate.

### Logged-in customer page
- Reordered the booking workflow so pickup/destination city, PIN and address are followed immediately by the map and location tools.
- Added numbered steps for locations, trip details, vehicle preferences and estimate/availability.
- Added a direct entry point to the dedicated rental marketplace search page.
- Improved Google address-component matching.
- Added a Places details fallback: if exact place details fail but the selected suggestion includes a configured service city, the city/PIN can still be populated and the estimate can use the configured city route.
- Kept the existing `/rides/estimate`, `/rides/available-vehicles`, and `/rides/book` workflow and its server-side validation.

### Dedicated rental marketplace
- Rebuilt `/rentals/search` as a responsive booking search card.
- Retained the exact backend parameter names: `pickupKey`, `dropKey`, `pickupAt`, `returnAt`, `journey`, and `mode`.
- Added pickup/destination swap, date defaults and client-side date validation.
- Rebuilt the visual hierarchy for rental results and booking request details.
- Changed the results page's Change search link to `/rentals/search`.

## Compatibility
- No Java controllers, repositories, entities, security rules, booking APIs, fare rules, payment flows, or database schemas were changed.
- Existing availability and booking validation remain server-side.

## Checks performed
- ZIP integrity.
- HTML parser checks on modified templates.
- Node syntax checks on inline JavaScript in modified templates.
- Form open/close counts.
- Duplicate ID checks.
- Checked for Thymeleaf-conflicting `[[` tokens in the modified templates.

## Not performed
- Maven compilation/tests: Maven is not installed in the execution environment.
- Live Google Maps/Places API calls: cannot be verified without the production browser session and Google Cloud response.
- Full end-to-end booking: must be tested against the deployed Render service and production database.
