# Google Places search — corrected source package

## Root cause of the previous failed release
The previous ZIP accidentally contained the unchanged `index.html`, `customer.html`, and `rental-search.html` templates. It included the new JavaScript file, but the forms were not wired to it. This release is rebuilt from the simplified vehicle-search source and verified against the actual packaged templates.

## Changes in this release
- Public homepage pickup and destination inputs are Google Places Autocomplete fields.
- Customer portal pickup and destination inputs are Google Places Autocomplete fields.
- Dedicated rental search pickup and destination inputs are Google Places Autocomplete fields.
- Each search form displays a map, pickup/destination markers, road distance and estimated driving time after place selection.
- Selecting a suggestion stores its formatted address, coordinates and matching configured service-city ID.
- Search requires both places to be selected from Google suggestions and mapped to configured service cities.
- Pickup date/time fields remain in place; server form values are generated on submit.
- Customer's separate detailed booking map remains initialized independently.
- Rental search controller now supplies the Google Maps browser key and preserves selected place addresses on results.

## Required Google Cloud setup
Set `GOOGLE_MAPS_BROWSER_KEY` in Render and allow Maps JavaScript API, Places API and Directions API (Legacy) for the browser route line. Restrict the browser key to production website referrers. Keep any server-side Routes API key private in Render.

## Verification
- All three search templates contain the updated Google Places inputs and shared script loader.
- All form data hooks point to real element IDs.
- No duplicate element IDs in the three modified templates.
- HTML parsing and form tag balance checks passed.
- Node syntax checks passed for the shared script and inline template scripts.
- ZIP integrity test passed.

## Not yet verified
- Maven compilation and application tests: Maven is not installed in the build environment.
- Live Google API calls: require production key, billing, enabled APIs and allowed referrers.
- Production browser end-to-end test.
