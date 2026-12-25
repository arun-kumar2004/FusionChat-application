# Fusion Chat - compact codebase guide

Updated 2026-12-25. Read before work and update after material changes. Source/configuration are authoritative. AGENTS.md supplies workflow/naming rules; AKS_REMEDIATION_PLAN.md is the original audit; AKS_IMPLEMENTATION_STATUS.md records issue status and verification.

## Project and identity

- Build root: FusionChat/; one Android module :app. Paths below are relative to that root. No Git repository detected; original-source rollback snapshot is outside the workspace in the Codex backups folder.
- Java/XML Views, AppCompat/Material, View Binding, RecyclerView/ViewPager2. Activities/fragments/adapters call Firebase directly; no established repository/ViewModel/DI layer. Preserve architecture and search callers before adding helpers.
- User-authorized Java source and Gradle namespace: com.arunkumarsingh.fusionchat. Main source: app/src/main/java/com/arunkumarsingh/fusionchat/. Tests share this root. Legacy capitalized suffixes/class/resource names remain; new helpers use AKS names.
- Installed application ID stays com.fusion.fusionchat. Firebase registration, serialized fields, database keys, version and signing contracts must remain compatible. Old launcher component is preserved through an activity alias targeting migrated SignUpActivity. Internal activities are nonexported.

## Feature map

- Launcher alias opens SignUpActivity; SignInActivity verifies OTP. AksAuthFlow checks Users/{authenticated UID}/username: existing profile opens MainActivity; absent/incomplete profile opens UserDataActivity. Read failures offer retry or explicit Complete profile. SplashActivity separately routes through walkthrough; it is not launcher. Verification and profile reads are bounded; saved account data is never inferred from a failed lookup.
- MainActivity toolbar and FragmentsAdapter tabs: ChatFragment, StatusFragment, CommunityFragment. Menu routes to profile/settings, terms, share/email. Its empty camera branch is not exposed by the current toolbar menu.
- ChatFragment/UsersAdapter list profiles and previews. ChatScreenActivity/MessageAdapter handle direct text/photo/camera-preview messages, typing/presence, reactions and deletion. ChatBotActivity/ChatBotAdapter/RetrofitAPI/MsgModel provide the Brainshop chatbot.
- StatusFragment/StatusAdapter and Status/UserStatus implement photo stories. CommunityFragment/CommunityAdapter create/list/join communities; CommunityChatScreen/CommunityMessageAdapter handle messages; CommunityDetailsActivity displays creator/members. SettingsActivity/UserDataActivity edit profiles.
- Source groups: Activities, Adapters, Models, Services, Database, fragments. XML layouts/themes/resources: app/src/main/res/.

## Data and safeguards

- Firebase phone Auth, Realtime Database, Storage and FCM. Correct config location: app/google-services.json. New user-supplied file matches installed ID and includes database URL/bucket; preserve it. It briefly disappeared and was restored during work. Client JSON does not provide deployed rules/backend access.
- Database keys: Users/{uid} (profile/token), chats/{room}/{messageId}, presence/{uid}, stories/{uid}/statuses, Community/{creatorUid}/{communityId} (members/messages). Direct rooms concatenate sender+receiver UID and mirror into reverse room. Storage roots: profile_pictures, chats, status, community_pics. Preserve these contracts.
- Direct text/photo and reaction/delete-for-everyone writes are atomic across rooms. Text drafts remain on failure; reaction/deletion updates target fields to avoid clobbering content. AksChatUpdates builds mirrored field maps. Durable/offline/media retry and server authorization remain open.
- AksCommunityMembership applies transactional, deduplicated joins/removals retaining creator/other members; local speculative events disabled. Member rows keep real UIDs and replace stale subscriptions. Community creation/messages acknowledge writes before clearing input. Profile saves use acknowledged partial updates preserving token/unknown fields.
- AksFirebaseSubscriptions owns screen listeners and guards queued callbacks. Story/community view teardown cancels uploads/releases bindings and ignores stale generations. Remaining adapter/profile/chat upload lifecycle needs work.
- MyFirebaseService validates notification/data-only content, handles token refresh and permission checks. Main offers opt-in. Privileged legacy FCM sending/key removed: OUTGOING PUSH REQUIRES A SECURE BACKEND AND IS CURRENTLY UNAVAILABLE. Owner must rotate exposed credentials.
- Legacy MyDatabaseHelper: Users.db v1; Users(uid/name/profilePicResId/about). Empty creation, no recursive reopen/dummy seed; undefined upgrades fail without deleting data. Schema/version unchanged; not primary storage.

## Build and current verification

- Wrapper Gradle8.0, AGP8.1.0, Google Services4.3.15; Java source/target8; min24/compile34/target34. Use JDK17. Java25 configuration failed; versions/dependencies unchanged. AGP SDK34 compatibility warning remains.
- Latest photo-fix debug build, 22 unit tests and lint pass (416 warnings, no errors); the earlier test APK predates the photo changes. Lint warnings remain unsuppressed. Earlier unsigned release build passed; it predates latest tab/chatbot patches and must be rebuilt for any release request.
- Connected RMX3660/API35: prior DB/identity (3) and OTP UI (2) tests passed. Current bounded-loading controller tests (3), authenticated three-tab journey (1) and explicit current-account server audit (1) passed. Runtime test credentials are not stored in source/docs. No real SMS was sent by configured-test-number instrumentation.
- Latest server audit: installed project fusion-chat-f1846; FirebaseUser.reload succeeded, confirming Authentication account on server. Authenticated REST read of its own Users/{uid} profile returned HTTP200, profile exists with username. No UID, phone, tokens or name values logged. Earlier HTTP423/deactivated blocker is resolved after user's Firebase change; random unused-path probe now returns HTTP200.
- AksDataLoadController bounds each tab's initial loading to15 seconds, stops progress/shimmer on success/empty/error/timeout, shows persistent unavailable/permission errors with Retry, and cancels watchdogs at view teardown. Retries detach old listeners. Empty status snapshots now clear stale rows; invalid story metadata is skipped.
- OTP screen supports editable/pasted six-digit input, persistent errors, scrollable Verify/Back, 30-second verification and 20-second profile-read watchdogs. Profile form remains editable during optional previous-data lookup; save confirmation is bounded and truthful.
- Aco is a hardcoded chatbot display name (Brainshop backend). Configured API hostname api.brainshop.ai fails DNS on the PC; HTTP/HTTPS requests could not reach it. Chatbot now uses HTTPS, typed encoded queries, per-screen session ID, bounded calls, truthful service state and restored failed drafts. Working AI replies remain unverified/provider-blocked; a user's existing phone draft was preserved rather than sent automatically.

## Remaining priorities

Secure notification backend/deployed rules/credential rotation; AI provider availability and removal of embedded provider access material (chat requests now HTTPS; manifest global cleartext still remains); durable pending work and remaining auth/lifecycle cases; community deletion races/server authorization; staged legacy AKS-prefix migration; localization/accessibility/adaptive UI and runtime regressions. SMS/policy permissions removed, storage API-capped, signup denial loop removed; telephony requirement retained. Builds do not establish production readiness while security/runtime acceptance remains open.


Photo upload investigation: configured bucket fusion-chat-f1846.firebasestorage.app returned HTTP404 with Google Storage metadata error "specified bucket does not exist". Presence of storage_bucket in JSON does not provision it. Owner must create/confirm Cloud Storage bucket and authenticated access, then verify matching config; current Firebase documentation requires Blaze for Storage. AksImageUploadController now bounds upload plus URL retrieval to30s, resets controls on failure/cancel, validates current account, and disposes safely. Profile setup/Settings use it; Settings waits for acknowledged DB update and invalidates local image cache. Chat publishes an atomic two-room photo message only after URL retrieval, with bounded DB acknowledgement. No personal images selected/sent automatically; positive live upload remains blocked by missing bucket.

Sharing: MainActivity R.id.share sends the resource-defined Google Drive URL through ACTION_SEND. See AKS_SHARING_GUIDE.md for APK upload, link permissions, same-file version replacement and effects on older installed builds. Share name: Fusion-chat-v1-by-Arun-kumar-singh. URL is configured in aks_share_download_url, name in aks_shared_file_name (strings.xml). Previous share URL replaced; no external Drive modification/publication performed.

Current share configuration: MainActivity builds ACTION_SEND text from aks_share_message, aks_shared_file_name and aks_share_download_url in strings.xml. New Drive file ID is 1OJPOTxRRy91yOq1Pk0lQndLx7sHq1kqt; old share link removed from main source.

Share update verified: assembleDebug/lintDebug passed; named debug APK Fusion-chat-v1-by-Arun-kumar-singh.apk exists under app/build/outputs/apk/debug and matches built APK hash. Previous Drive share ID absent from compiled DEX/resources. External Drive file content/name unchanged by agent.
