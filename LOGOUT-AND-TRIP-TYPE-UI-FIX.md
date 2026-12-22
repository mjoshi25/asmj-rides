# ASMJ Rides — Visible sign-out and one-way / round-trip selection

## Changes
- Added a visible authenticated Sign out button to the shared authenticated header fragment, so it is available without opening the hamburger menu on pages using that header.
- Added visible Sign out actions to standalone public homepage, vehicle-results header, and support page footer.
- Added a visible Journey Type selector (One way / Round trip) to:
  - Public homepage vehicle search
  - Dedicated rental search page
  - Logged-in customer vehicle search
- Added return date and return time fields that appear only for Round trip.
- Updated shared Places search JavaScript to submit the selected journey type and actual return date/time; one-way retains the existing internal end-time placeholder.
- Validates that return date/time is later than pickup before submitting.
- Retains the current Places API New autocomplete, route map, fare calculation, booking handoff and existing API keys.

## Verification
- HTML parser checks passed for the five modified templates.
- Node JavaScript syntax check passed.
- Source-level assertions passed for all three trip selectors, return date/time controls and visible logout actions.
- Maven build and live browser/Render tests were not run in this environment.
