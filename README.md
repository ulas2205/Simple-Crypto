<p align="center"><img src="icon-512.png" width="128" alt="SimpleCrypto logo"></p>

# SimpleCrypto

A simple file encryption app for Android. There is no vault file; you create folders inside the app and files and folders from your phone's storage are copied into them encrypted.

By **Ulaş Çavuşoğlu** ([@ulas2205](https://github.com/ulas2205))

## Download

Android APK: [simplecrypto.apk (v1.0)](https://github.com/ulas2205/Simple-Crypto/releases/download/v1.0/simplecrypto.apk)

## Usage

1. On first launch, set an app password (at least 8 characters;
   uppercase, lowercase, a digit and punctuation are required).
   While setting the password you may optionally enable "Permanently
   delete files after 3 wrong attempts". When it is on, the 3rd wrong
   attempt permanently deletes all encrypted files (a warning is shown
   on screen) and resets the password. This option can only be chosen
   during the first setup; it cannot be changed later. When it is off,
   there is no limit on wrong attempts.
   If you forget your password, the encrypted files cannot be opened; there is no recovery.
2. On the main screen, type a folder name and tap **Create folder**.
3. Open the folder and use **Add file** for single/multiple files or
   **Add folder** for a whole folder tree.
4. When adding finishes, the app asks whether the originals should be
   **permanently deleted**. Deletion never goes to the trash.
   If the picker/provider does not allow deletion, the original stays
   where it is and the app tells you.
5. Use **Decrypt** on a file to save its decrypted form where you
   choose (export). Use **Delete** to permanently delete the encrypted copy.

## Encryption

- **AES-256-GCM** (a random 12-byte nonce per file; the integrity tag
  detects tampering). GCM was chosen over raw AES-CBC.
- Encrypted file and subfolder names are random on disk; the original
  name becomes visible inside the app after you enter the password.
- After unlocking, text/image files can be previewed inside the app;
  single or bulk export (decrypt) is supported.
- The key is derived from the app password with **PBKDF2-HMAC-SHA256**,
  600,000 iterations (256 bit). The salt is generated randomly.
- Encrypted files are stored in the app's private area under
  `files/klasorler/<random-folder-id>/` with random `.enc` names.
- If the app is uninstalled, the encrypted copies in its private area
  are deleted too. Export with **Decrypt** first.

## Build (Windows)

```powershell
powershell -ExecutionPolicy Bypass -File android\build.ps1
```

Output: `android\build\simplecrypto.apk`
(Requires: Android SDK build-tools 36, platforms android-37,
Android Studio JDK; the script creates the `simplecrypto.jks`
keystore itself if it does not exist.)

Install:

```powershell
adb install -r android\build\simplecrypto.apk
```

## Notes

- Permissions: the app requests no internet/storage permission. File
  and folder selection uses the system file picker (SAF); read/write
  permission for the selected items is persisted where possible.
- "Delete after 3 wrong attempts" can only be selected during the
  first password setup; when on, the counter is persistent and resets
  on a correct password.
- Deleting the original depends on picker/provider permission. If it
  is not granted, the app does not delete the original; it just informs you.

## Status

First release (1.0): password, folder creation, file/folder adding,
asking about permanently deleting the original, decrypting (export)
and permanent deletion are included.

## Support

If this app is useful to you, you can buy me a coffee:

<p><img src="assets/bitcoin-512.png" width="48" alt="Bitcoin logo"> <b>Bitcoin (BTC):</b></p>

```
bc1qwldk2dzlvxc6xqyvtxqz6ade90srvlxkvxfazs
```

**IBAN (bank transfer):**

```
TR22 0003 2000 0000 0090 2780 07
Ulaş Çavuşoğlu
```
