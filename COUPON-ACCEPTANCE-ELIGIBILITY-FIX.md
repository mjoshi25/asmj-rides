# Coupon acceptance / vehicle eligibility correction

## Change
Admin festive campaign eligibility now trusts the persisted ACCEPTED provider response for a provider currently associated with the vehicle. It no longer additionally requires that provider ID to remain in the campaign's original invitation snapshot. This avoids stale invitation snapshots blocking a valid, already-recorded acceptance after vehicle associations change.

The eligibility check also supports legacy response maps keyed by provider email. The admin vehicle-association dashboard uses the same accepted-response interpretation so it does not disagree with booking search.

## Preserved safeguards
- Campaign must be ACTIVE and within its start/expiry window.
- Maximum total redemptions and per-customer limits remain enforced.
- An admin campaign still requires an accepted response from a current vehicle owner, assigned driver, managing agent, or approved vehicle-authorized travel agent.
- Provider-created vouchers retain their own vehicle restrictions and provider ownership checks.
- The accept/decline endpoint continues to verify that the responding account was invited.

## Verification
- Source-level checks confirm both booking eligibility and admin vehicle dashboard use accepted-response matching.
- ZIP archive integrity checked after packaging.
- Maven compilation and live Render/MongoDB testing were not run because Maven is unavailable in this environment.
