# clientseedcracker (Android / Minecraft Bedrock)

This is the uploaded Bedrock Seed Probe Android project, branded as `clientseedcracker`.
It uses a Go Bedrock client library and a Kotlin/Jetpack Compose Android interface.

## Build an APK using only an Android phone

GitHub Actions compiles the Android app in the cloud. You only need a browser and a GitHub account.

1. Extract this ZIP on your phone (for example with ZArchiver).
2. Create a new GitHub repository named `clientseedcracker`.
3. Upload the *contents* of this folder to the repository root. Include the hidden `.github/workflows/build-apk.yml` file. If the mobile upload page hides dot-folders, enable Desktop site in your browser.
4. Open the repository's **Actions** tab and select **Build clientseedcracker APK**.
5. Tap **Run workflow** if the workflow has not started automatically.
6. Wait for the workflow to finish. If it fails, open the failed job and inspect the first actual error in the build log.
7. On a successful run, open the workflow run, scroll to **Artifacts**, and download `clientseedcracker-debug-apk`.
8. Extract the downloaded artifact ZIP and install `app-debug.apk`. Android may ask you to allow installs from your browser or file manager.

## Important limitations

- This app reads the world-seed field supplied by the server during the Bedrock login/start-game exchange. It does not derive a hidden seed from terrain or structures.
- If the server sends a placeholder (commonly 0 or -1), changes the value between sessions, or hides it, the app cannot reveal the real seed.
- It uses Xbox/Microsoft sign-in. Sign in only through the official Microsoft flow shown by the app; never share your password or authentication tokens.
- A protocol mismatch can prevent joining until the bundled Bedrock protocol library supports the server version.
- The original project says it has not been compiled in its authoring environment. The GitHub Actions build must succeed before an APK exists. This ZIP is source code, not an APK.
