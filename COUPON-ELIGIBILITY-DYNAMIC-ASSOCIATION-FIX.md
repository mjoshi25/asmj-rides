# Festive coupon eligibility – dynamic vehicle association fix

## Root cause
Admin festive campaigns were stored with a snapshot of vehicle IDs captured when the campaign was created. The provider invitation/acceptance was stored against account IDs, but later eligibility checks also required the current vehicle ID to be present in that old snapshot. If a vehicle was re-created, re-saved through a workflow that changed its ID, or otherwise differed from the campaign snapshot, an owner could correctly see `ACCEPTED` while the admin vehicle-association dashboard and customer booking flow showed no applicable coupon.

## Changes
- Admin festive campaigns are now provider-consent based and are not restricted by a frozen vehicle-ID snapshot.
- Existing admin campaigns ignore their historical `vehicleIds` snapshot during search eligibility, booking submission, and provider quote revalidation.
- The admin vehicle-association dashboard now reports an admin campaign when an associated owner, assigned driver, managing agent, or approved authorized agent has accepted it.
- The admin invitation ledger resolves linked vehicles from current vehicle associations, including for older campaigns.
- Provider-created vouchers retain their explicit selected-vehicle restrictions; only admin campaigns use dynamic provider association.
- Acceptance remains restricted to invited accounts with a saved `ACCEPTED` response. Campaign status, start/end dates, redemption limits, and customer-use limits remain enforced.

## Validation
- Source-level assertions passed for search eligibility, booking eligibility, dashboard eligibility, dynamic campaign creation, and invitation/acceptance checks.
- ZIP integrity check passed.
- Maven is not installed in this environment, so a Java/Maven build was not run.
- No live MongoDB/Render or browser end-to-end test was possible here.
