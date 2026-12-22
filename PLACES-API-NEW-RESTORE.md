# ASMJ Rides — Restore Existing Google Places API (New)

## Purpose
Correct the regression introduced when the shared vehicle-search autocomplete was changed to the legacy `google.maps.places.Autocomplete` widget.

## What changed
- Restored `google.maps.places.AutocompleteSuggestion.fetchAutocompleteSuggestions()` (Places API (New)).
- Restored the New API place-selection flow: `placePrediction.toPlace()` followed by `place.fetchFields(...)`.
- Added custom suggestion dropdowns to pickup and destination inputs on:
  - Public homepage
  - Logged-in customer portal
  - Dedicated rental search page
- On selection, stores the formatted address, coordinates and matching configured service-city ID.
- Retains the shared Google Maps map, pickup/drop markers, route preview, road distance and driving-time display.
- Uses one Google Maps JavaScript loader per page and the existing `googleMapsBrowserKey` configuration.
- Does not add a new API key, new environment variable, new Google Cloud project or new Maps API integration.
- Preserves existing booking search endpoints and the customer's full-address entry after vehicle selection.

## Verification performed
- HTML parser checks for the three modified templates.
- Balanced form tags and unique HTML IDs.
- Exactly one Google Maps JavaScript loader per modified page.
- Loader callback points to the shared initializer.
- JavaScript syntax check with Node.
- Confirmed the new shared search script calls `AutocompleteSuggestion.fetchAutocompleteSuggestions()` and does not instantiate the legacy `google.maps.places.Autocomplete` widget.
- ZIP integrity check.

## Not performed
- Maven compile/tests: Maven availability was checked separately; no build was run if Maven is absent.
- Live Google Cloud / Places / Directions requests or production end-to-end tests. Those depend on the existing deployed key, enabled APIs, billing and browser referrer restrictions.
