# Vehicle Association Dashboard and Mobile Navigation Fix

## Included
- Added admin-only `/admin/vehicle-associations` dashboard.
- Shows every registered vehicle with its fleet owner, directly assigned driver, managing travel agent, and other agents with approved vehicle authorization.
- Shows active admin festive coupon codes only when the campaign applies to that vehicle and at least one associated owner/driver/authorized agent has accepted participation.
- Added dashboard access from the admin quick links and authenticated admin navigation.
- Admin festive campaign invitations now include travel agents with approved `AgentVehicleAuthorization` records for eligible vehicles, in addition to owners, managing agents and assigned drivers.
- Replaced the legacy vehicle-results header with the shared authenticated navigation and loaded the shared menu script.
- Added a mobile overlay menu rule for the public home header so the menu no longer expands into page flow or overlaps content with low-contrast links.
- Added responsive dashboard styles for mobile, tablet and desktop.

## Validation performed
- Node syntax check passed for `app-ui.js`.
- HTML parsing passed for the new dashboard, admin page, navigation fragment, home page and vehicle results page.
- Targeted source assertions passed for admin route, owner/driver/agent association mapping, accepted-coupon eligibility, approved travel-agent invitation inclusion, and menu wiring.
- Maven compilation and live Render/MongoDB/browser testing were not run in this environment (Maven executable is unavailable).

No new API key, external service or dependency was added. Existing booking, approval and coupon rules are retained.
