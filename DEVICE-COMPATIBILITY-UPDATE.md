# ASMJ Rides – Device Compatibility Update

## Scope
- Responsive layout pass for phones (320px+), small/large tablets, laptops and desktop screens.
- Reworked responsive breakpoints for landing/search, booking, vehicle results, dashboards, admin/finance pages, coupon pages, forms, action groups and tables.
- Long addresses, codes and status values wrap rather than expanding the viewport.
- Tables scroll within their own containers on narrow screens.
- Touch controls retain usable tap sizes; inputs use a mobile-friendly minimum text size to avoid iOS focus zoom.
- Navigation dropdown is bounded by viewport height for portrait and landscape devices.
- Updated stylesheet cache version in templates so browsers fetch the new responsive CSS after deployment.

## Behaviour preserved
No controller, database, booking, fare, coupon, location, Google Maps or authentication logic was changed. No new API key, library or external dependency was introduced.

## Validation
- All 42 Thymeleaf templates checked; all page templates contain a viewport meta tag (the navigation fragment is not a standalone page).
- CSS parsed with tinycss2: 1,336 top-level rules and zero parse errors.
- CSS brace counts balanced.
- Java source was not modified.
- No Maven build or live-device/browser testing was performed in this environment. Please verify representative screens on actual Android/iOS devices and desktop browsers after deployment.
