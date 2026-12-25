# Firebase phone authentication setup

Application ID: com.fusion.fusionchat (source namespace differs deliberately).

The installed debug build uses these PUBLIC signing-certificate fingerprints:

SHA-1: 82:5E:F8:35:DA:BF:07:03:40:11:F2:11:98:C3:43:40:AA:B9:C7:3E
SHA-256: 57:F6:A5:D5:69:36:05:5C:47:55:3B:9D:63:E1:B2:54:BC:FF:FE:B0:20:3A:BC:D9:E9:F9:A4:D4:E0:70:5C:FB

In the Firebase project owning app/google-services.json:

1. Project settings > Your apps > Android com.fusion.fusionchat: add the SHA-1 and SHA-256 fingerprints above for this debug certificate. Production signing fingerprints will differ.
2. Authentication > Sign-in method: enable Phone. Review SMS region policy for the intended country and current project SMS/billing/quota requirements; follow the actual returned error rather than enabling unrelated services.
3. Download the refreshed google-services.json after Android app configuration changes and replace the app-module file, then rebuild/install.
4. Retest from the phone; never share real OTPs or put real test numbers/credentials in source. Do not disable verification or weaken database rules.

Official documentation: https://firebase.google.com/docs/auth/android/phone-auth

AksPhoneAuth logging stores only error identifiers, not exception bodies, phone numbers or OTPs. Exact recent failure was not present in available filtered logs, so missing fingerprints/provider/SMS policy are configuration checks, not a confirmed diagnosis.

After Firebase phone authentication succeeds, AksAuthFlow reads Users/{authenticated UID}/username. Existing complete profile opens MainActivity; absent/incomplete profile opens UserDataActivity, which loads any existing partial fields. Read failures remain errors with retry, never a false new-user result. Existing details must be in the connected Firebase project; changing project configuration does not migrate accounts/data from another project.

Confirmed live verification diagnosis: sanitized AksPhoneAuth identifiers include BILLING_NOT_ENABLED and ERROR_TOO_MANY_REQUESTS (Firebase status17010). Real SMS is blocked by project billing; repeated attempts are throttled. Firebase states verification SMS requires the Blaze plan: https://firebase.google.com/docs/auth/limits . Owner must configure billing if choosing paid SMS, verify Phone provider/SMS region policy and certificate fingerprints, then retry after throttling clears. No billing changes or bypass performed. Updated account routing is installed; successful real SMS and old/new account journeys remain blocked by server prerequisites.
