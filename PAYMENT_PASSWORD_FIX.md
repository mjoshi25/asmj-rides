ASMJ Rides rental payment and password update
- Assigned driver verifies/rejects rental payment; rejection requires a reason.
- Admin routine rental verification removed; existing settlement and refund workflows retained.
- Forgot password link added. Automatic reset email uses SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD, MAIL_FROM and APP_PUBLIC_URL (HTTPS public origin).
- If email is unavailable, existing admin-issued reset-code flow remains as fallback.
- Reset tokens expire and are single-use. Password changes invalidate sessions through existing filter.
- Ride dispatch payment workflow is unchanged; this patch targets the reported rental workflow.
- Run Maven tests and verify MongoDB/SMTP integration before deployment.
