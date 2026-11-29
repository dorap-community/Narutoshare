# Build Naruto Share APK using only an Android phone

This project includes a GitHub Actions workflow. GitHub's cloud runner builds the APK; you do not need Android Studio or a computer.

## Steps

1. Download and extract `NarutoShareAndroidProject.zip` on your phone.
2. Sign in at https://github.com/ and create a **new public or private repository** named `NarutoShare`. Do not initialize it with a README, license, or .gitignore.
3. In the repository, choose **Add file → Upload files**.
4. Upload the contents of the extracted `NarutoShareAndroid` folder, keeping the folder structure. Make sure the hidden `.github/workflows/build-apk.yml` file is included. If your file manager hides dot-folders, enable **Show hidden files** first.
5. Commit the uploaded files to the `main` branch. The workflow should start automatically.
6. Open the repository's **Actions** tab. Open the latest **Build Naruto Share APK** run and wait for it to finish.
7. Under **Artifacts**, tap `Naruto-Share-debug-APK` to download the ZIP. Extract it and install `app-debug.apk`.
8. If Android blocks installation, allow **Install unknown apps** for the browser or file manager you used, then install again.

## Important

- This is a debug APK produced by GitHub Actions, not a Play Store release.
- The build has not been verified on a physical phone. If the GitHub run fails, open it and share the error log so the project can be corrected.
- File sharing currently works over the same reachable Wi-Fi/hotspot network. Keep Naruto Share open while sharing. Do not use an untrusted network; the local transfer page does not yet provide login or encryption.
