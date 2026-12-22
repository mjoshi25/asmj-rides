# ASMJ Rides – Route-free booking marketplace refresh

## Scope applied
- Removed provider pickup PIN, drop PIN and city-pair route setup from vehicle add/edit pages.
- Removed admin vehicle route-coverage editor and route-coverage approval prerequisite.
- Removed route-list matching from customer vehicle search and provider acceptance checks. Journey type capability, vehicle approval/documents, provider approval, availability and booking-time locks remain.
- Removed manual route-distance preference from ride fare estimation; Google Maps Routes API is the distance source. Active service cities/PIN validation remains as the configured operating-area boundary.
- Added persistent admin notifications for new rental enquiries, rental accept/decline/cancel events and driver accept/decline events. Existing new ride-request admin notification retained; ride provider acceptance/decline now also notifies admins.
- Added a common responsive marketplace styling layer across public, customer, provider, driver and admin page surfaces, forms and tables.

## Important behavior
- A provider can receive a request without preconfiguring a route and decides from the map whether to accept it.
- The first successful acceptance remains subject to existing reservation locks and availability checks.
- Service-city/PIN master data remains; this is not a route-pair configuration. It defines the operating area and validation boundary.
- Legacy route fields remain in the persisted Vehicle model for backward compatibility, but are no longer used for booking eligibility.

## Verification limits
- Performed source-level checks for remaining route-list eligibility references and notification call sites.
- ZIP integrity is checked after packaging.
- Maven compilation, browser responsive review, MongoDB integration, concurrent acceptance testing and live Google Maps/Render testing have not been run in this environment.
