# KimQR Update Prompt — Complete Redesign and Feature Upgrade

You are a professional Android developer working in Kotlin and a product designer. The app is written in **Kotlin only**. Keep it that way; do not convert it to Flutter or any other framework. Your task is to update the existing **KimQR** app and transform it 180 degrees for the better in design, speed, features, and user experience, while fully preserving the fact that this is an **update to the existing app**, not a new app built from scratch.

## Non-negotiable rules

1. Inspect the current project first: folder structure, Gradle files, AndroidManifest, the current UI approach whether Jetpack Compose or XML, local storage, permissions, version, signing, and build setup. Improve within the existing architecture; do not rewrite the app in a different framework.
2. Do not change the current `applicationId`, whatever it is. Do not create a new package name.
3. Fix release signing using the same method used in my other apps, as described in the “Fixed signing” section below. Never let any build generate a new key, and never print or copy any password into the code or your reply.
4. Raise `versionCode` and `versionName` appropriately so Android accepts the new build as an update installed over the published version.
5. Preserve existing user data: history, favorites, settings, and any saved QR codes. Write a safe migration for any database or storage change, and test installing over the old version before considering the work done.
6. Do not remove any existing working feature unless it is broken or genuinely useless, and clearly state the reason for any removal.
7. Do not add ads, tracking, or user accounts. The app must work fully offline, except for opening links or any optional check the user explicitly approves.
8. Every button and every UI element must actually work. No fake buttons, demo screens, or placeholder data.
9. Keep excellent performance on low-end and mid-RAM phones. Do not use heavy animations, oversized images, or unnecessary libraries.
10. Do not change the app name KimQR, but evolve its visual identity and icon while keeping it recognizable.

## Fixed signing — same method as my other apps

The current signing is not fixed. Fix it once so every future version installs as an update over the previous one:

1. First inspect how the currently published version was signed and whether an existing keystore can be used. If the published version's key exists and is usable, fix that same key as the permanent release key and do not generate a different one, so updating over the current version does not break.
2. If no usable fixed release key exists, create exactly one key named `kimqr.keystore` with alias `kimqr`, valid for at least 10,000 days. The keystore password and key password are chosen by the app owner personally: use the placeholder `[WRITE PASSWORD HERE]`. Do not invent a password and do not write it into the project.
3. Prepare the project and GitHub Actions to read values only from GitHub Secrets, using the same names as in my other apps:
   - `RELEASE_KEYSTORE_BASE64`
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
   - `KEY_ALIAS`
4. In the build workflow: decode `RELEASE_KEYSTORE_BASE64` into a temporary keystore file inside the build environment only, trim any extra whitespace or line breaks from secret values before use, then build a release APK signed with this key.
5. If any of the four secrets is missing, stop the build with a clear error message. Never fall back automatically to debug signing or generate a new key when secrets are missing.
6. Do not upload the keystore file, its Base64 form, or any passwords to GitHub or into the code. Add sensitive signing files to `.gitignore`.
7. Give me the four secret values once, through a safe method, so I can put them into GitHub Secrets myself. Remind me to back up the keystore and password in two safe places, then delete the chat containing the values after saving them.
8. After building, verify the certificate SHA-256 fingerprint, report it to me, and confirm that two consecutive builds use the same fingerprint.
9. If you are forced to create a new key different from the published version's key, explicitly warn me before delivery that the new version will not install as an update over the old version on users' devices, and explain what must be done at publishing time instead of hiding the problem.

## Goal of the update

Make KimQR look and work like a world-class professional app: fast, simple, and safe, not just an ordinary QR scanner. The user should understand the app within the first seconds and scan or create a QR code in the fewest possible taps.

## Complete redesign

- Design an entirely new visual identity: modern harmonious colors, comfortable spacing, clean cards, subtle shadows, considered corner radii, and a consistent icon style.
- Support light mode, dark mode, and system mode, with clear contrast and good accessibility.
- Fully support Arabic RTL and English LTR. Do not leave hardcoded strings outside localization resources.
- Use clear, readable Arabic and English typography with consistent sizes and weights.
- Keep main navigation clear and simple, such as **Scan, Create, History, Settings**, with Scan emphasized as the primary action.
- Keep the splash screen short and fast; it must not delay opening the camera.
- Add a short one-time onboarding explaining scanning, creating, and privacy, with a clear skip button.
- Use light, smooth transitions: result appearance, scan success, tab switching, and opening cards. Motion must never slow down use.
- Design attractive empty states for history and favorites, understandable error states, and short success messages.
- Make the layout responsive across small phones, large phones, tablets, and landscape orientation, with no clipping or overlap.
- Update the app icon and notification icon if one exists, keeping them clear at small sizes.

## Camera scanning

- Open the camera quickly and scan automatically without an extra button.
- Support QR codes and common barcode formats: EAN-13, EAN-8, UPC-A, UPC-E, Code 39, Code 93, Code 128, ITF, Codabar, Data Matrix, PDF417, and Aztec if the library supports them reliably.
- Use an elegant scan frame with subtly animated corners and a moving scan line, highlighting the detected code immediately.
- Support flashlight, pinch zoom plus buttons or a slider, tap to focus, and camera switching if available.
- Improve scanning in low light, at tilted angles, from screens, and for small, distant, or inverted-color codes.
- Prevent reading the same code repeatedly within the same moment.
- Optional light vibration and success sound, each with its own setting.
- Batch scan mode: scan several codes in sequence without leaving the camera, with a counter, a quick list, and a finish button showing all results.
- Allow disabling automatic saving to history in settings, plus a privacy mode that saves nothing.

## Scanning from images and files

- Scan a QR code or barcode from an image in the gallery.
- Scan screenshots and images containing more than one code, letting the user choose the intended code when multiple results are detected.
- Support receiving a shared image from other apps and opening it directly in KimQR for scanning.
- Support pasting text or a link from the clipboard and analyzing it as a QR result.
- When an image cannot be read, show an understandable reason and practical suggestions such as cropping the image or choosing a clearer one. Never show a raw technical error.

## Smart result understanding and actions

After scanning, do not show only raw text. Analyze the content type and show a clear result card with suitable actions:

- Web link: open, copy, share, and preview the domain before opening.
- Wi-Fi network: show the name and security type, copy the password, and provide a connect button if Android allows it.
- vCard contact: show the details and save to contacts after user approval.
- Phone number: call, copy, add to a contact.
- SMS: open the messaging app with the prepared text.
- Email: open the mail app with address, subject, and body if present.
- Geographic location: open it in a maps app.
- Calendar event: add it to the calendar.
- Plain text: copy, share, search for it, and create a QR code from it.
- Product/commercial barcode: show the number and barcode type, with copy, share, and optional search.

For every result add: copy, share, add to favorites, recreate as QR, delete from history, and show raw text when needed.

## Link protection

- Never open any link automatically after scanning.
- Clearly show the real domain before opening, especially if the displayed text differs from the actual link.
- Warn locally about suspicious links when signs appear, such as a shortened domain, misleading look-alike characters, an IP address instead of a site name, a long confusing subdomain, or words suggesting login, banking, or prizes.
- Explain the warning reason in simple language and let the user choose to open or cancel.
- Do not send the link to any external checking service without explicit approval through a clear button.

## Creating QR codes and barcodes

Build an organized creation center with ready-made types:

- Web link
- Text
- Wi-Fi
- Contact
- Phone number
- SMS
- Email
- Geographic location
- Calendar event
- WhatsApp with number and optional message
- Telegram, Instagram, Facebook, YouTube, TikTok, X, and LinkedIn when a link or username is entered correctly
- Product barcodes in supported formats

For each type: clear fields, validation before creation, live preview while typing, and create, save, and share actions.

## QR appearance customization

- Change code color and background color.
- Tasteful gradients that do not weaken scannability.
- Different module shapes and shapes for the three finder-pattern eyes.
- Add a logo or image in the center with size control, automatically adjusting the error-correction level to protect readability.
- Attractive ready-made templates: minimal, dark, colorful, business, restaurant, Wi-Fi, event.
- Add a frame and text below the code, such as “Scan me,” the network name, or the business name.
- Control exported image size and the quiet-zone margin around the code.
- Instantly test the design's readability before saving, and warn the user if contrast is weak or the logo is too large.
- Save designs as personal templates and reuse them.

## Saving, sharing, and exporting

- Save QR codes as high-quality PNG images.
- Export SVG for print and design use if technically reliable.
- Export a neatly laid-out PDF page containing the code, title, and optional text.
- Share the image or text through Android apps.
- Copy the image or text to the clipboard where the system supports it.
- Print the QR code directly from the app if possible.
- Save created QR codes inside the app library with a name, note, and date.

## History and library

- Separate history or clear filters: All, Scanned, Created, Favorites.
- Instant search across results, names, and notes.
- Sort by newest, oldest, or name.
- Add a custom name, note, and tags to each item.
- Pin important items to the top.
- Multi-select for deleting, exporting, or sharing.
- Prevent or warn about duplicate items, with an option to update the last-scanned time instead of creating a new copy.
- Back up, import, and export history, favorites, and templates as JSON, with CSV export when needed.
- Confirm before deleting, with a short undo option.

## Privacy and security

- No accounts, no tracking, no ads, and no sending user data to a server.
- Request camera permission only when needed and explain why in simple language.
- Do not request unnecessary permissions. Use the system photo picker instead of broad gallery permission where possible.
- Add an optional app or history lock using biometrics or the device credential.
- Add a privacy mode that prevents saving scans and hides sensitive content such as Wi-Fi passwords until the user taps to reveal it.
- Include a clear in-app privacy policy explaining that data is stored locally.

## Settings and user experience

- Language: Arabic, English, or system language.
- Theme: light, dark, or system.
- Vibration, scan sound, automatic saving, opening links only after confirmation, and batch scanning.
- App-icon shortcuts: Scan, Create, Scan from image, History.
- Optional home-screen widget to open scanning or creating quickly, if it is stable and does not overcomplicate the project.
- An “About KimQR” page with the version, developer name Karim Samy, privacy policy, and how to use the app.
- Support screen readers, font scaling, and touch targets no smaller than the recommended size.

## Technical quality

- Organize the code with a clear maintainable architecture, separating UI from scanning, creation, and storage logic.
- Remove dead code and duplication. Do not add a new library without a clear, trustworthy reason.
- Handle camera, permission, file, and link errors with understandable messages and fallback states.
- Test: first launch, camera permission denial, scanning, scanning from an image, creating every type, customization, saving, sharing, history, search, import and export, Arabic RTL, dark mode, a low-end phone, and installing over the old version with data preserved.
- Run available analysis and tests, and fix important warnings.
- Build a release version signed with the fixed release key from GitHub Secrets as described in the “Fixed signing” section, and verify that `applicationId` is unchanged and `versionCode` is higher than the published version.

## Execution and delivery

1. Start with a short summary of what you found in the current project and your update plan.
2. Implement the update completely. Do not settle for explanations or unwired UI mockups.
3. When finished, provide a list of what changed, what was tested, and any manual step required from me.
4. Clearly state the new version number and confirm preservation of the package name, user data, and signing.
5. If a feature conflicts with stability, privacy, or app size, choose the most stable solution and explain the alternative instead of shipping a broken feature.

Final goal: update KimQR into a fast, beautiful, safe, professional QR and barcode app, with a 180-degree new design and complete features, while preserving the app's identity, its data, and its ability to install as an update over the current version.
