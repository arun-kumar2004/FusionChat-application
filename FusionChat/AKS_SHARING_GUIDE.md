# Fusion Chat APK sharing and link updates

Current implementation: MainActivity.onOptionsItemSelected handles R.id.share using ACTION_SEND, text/plain and the stored Google Drive file URL. Source path: FusionChat/app/src/main/java/com/arunkumarsingh/fusionchat/Activities/MainActivity.java. The app sends that URL through Android's share sheet.

## First shared download link

1. Produce the intended signed APK. The current debug APK is for testing. Keep the signing key for future in-place updates; preserve applicationId and increase versionCode when releasing a newer app version.
2. Upload the APK to your Google Drive account.
3. Share > General access > Anyone with the link, Viewer (where your account policy permits). Leave download available.
4. Copy link; test it in a signed-out/private browser window and verify the expected APK downloads.
5. Supply the copied URL to update the app Share action, then rebuild/install the changed app and verify its share text. Current share name: Fusion-chat-v1-by-Arun-kumar-singh. Current URL: https://drive.google.com/file/d/1OJPOTxRRy91yOq1Pk0lQndLx7sHq1kqt/view?usp=sharing . Both are defined in app/src/main/res/values/strings.xml (aks_shared_file_name, aks_share_download_url).

## Keep the same URL for newer APKs

For the same Drive file: More/File information > Manage versions > Upload new version. Replace the APK version while retaining the original file item and its sharing permissions. Check the link/download afterward. This avoids embedding a different URL in every app release. Uploading a separate file produces a different file link.

Changing a hardcoded URL affects only app builds containing that source change. Already installed older builds continue sharing their old stored URL. Replacing the APK version behind the same original Drive file lets those links continue serving the latest uploaded file. Download-link replacement does not automatically install an app update; users still download/install it.

Official references:
- https://support.google.com/drive/answer/2494822
- https://support.google.com/drive/answer/2409045

The user-provided URL replaced the previous share URL in the app. No Drive upload, remote file rename, sharing-permission change, publishing or signing change was performed. The specified name is used in shared text; renaming the hosted Drive file is a separate Drive operation.

Verification: assembleDebug and lintDebug passed under JDK17. Named debug APK: FusionChat/app/build/outputs/apk/debug/Fusion-chat-v1-by-Arun-kumar-singh.apk. Its SHA-256 matches app-debug.apk; ZIP integrity passed; previous share file ID is absent from DEX/resources. Install this build to update an existing app Share action, and upload it through Manage versions on the intended Drive file to distribute the change. Hosted Drive file name/content was not modified by the agent.
