# Map Initialization Regression Fix — 21 December 2026

## Problem
After the Places autocomplete change, the public landing page and customer booking page could remain on the static map placeholder instead of rendering Google Maps. The Maps JavaScript loader requested the Places library as part of the initial Maps script URL. This coupled base map initialization to Places availability/authorization and meant a Places-library failure could prevent the map callback from running.

## Changes
- Load the core Google Maps JavaScript API without `libraries=places` so map initialization is independent of Places autocomplete.
- Initialize the interactive map, geocoder, directions service and route renderer first.
- Load Places using `google.maps.importLibrary('places')` asynchronously after the map is already visible.
- Keep manual geocoding search and map-click selection available if Places autocomplete fails.
- Remove the static placeholder once map initialization begins.
- Add explicit map-load/authentication error messages for both landing and customer pages.
- Apply the same separation to `/` and `/customer`.

## Required Google Cloud APIs
- Maps JavaScript API
- Geocoding API (manual Find and reverse geocoding)
- Places API (New) (live autocomplete only)
- Directions API (browser route preview)
- Routes API (server-side road distance/fare estimates)

## Verification
- Inline JavaScript syntax checks: passed with Node.js.
- ZIP integrity: passed.
- Maven compilation and live Google Maps verification: not run in this environment.
