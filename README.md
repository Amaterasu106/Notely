<div align="center">
  <img src="./assets/icon.png" alt="Notely Icon" width="112" />
  <h1>Notely</h1>
  <p><strong>Bold, tactile, 100% offline-first Android notes app</strong> — zero bloat, zero ads, zero permissions.</p>
  <p>
    <a href="https://github.com/Amaterasu106/Notely/releases/latest">
      <img src="https://img.shields.io/github/v/release/Amaterasu106/Notely?style=flat-square&color=D8FA4E" alt="Latest Release" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B_(API_26–35)-141414?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Permissions-None-A2F8B4?style=flat-square" alt="Zero Permissions" />
    <img src="https://img.shields.io/badge/License-MIT-CBE8EF?style=flat-square" alt="MIT License" />
  </p>
</div>

---

## Features
- **My Notes (Bento Grid & List):** Soft pastel cards with live search, `All / Important / Bookmarked / Trash` filters, `#hashtag` chips, interactive checklists, sketch thumbnails, and one-tap **Show all** filter recovery.
- **Full-Color Note Editor:** Auto-save, 7 pastel note themes, tags, star/bookmark, checklist CRUD, freehand **Sketch Pad** PNG attachments, move-to-folder, and Android Share sheet.
- **Today's Notes (Sticky Board):** Framed cork/clean board with draggable, sharp-cornered tilted square sticky notes decorated with **3D push pins**, **metal paperclips**, and **washi tape**.
- **Folders:** Live SQLite note counts, custom folder creation with color picker, and safe delete (reassigns notes to `General`).
- **Tasks & Alerts:** Olive & lime header framing a rounded sheet with a striped progress bar, `In Progress / Completed` tabs, and grouped reminders.
- **Dual Themes & Styles:** Switch live between **Obsidian Dark / Paper Light** and **Soft Bento / Outlined Neo** (crisp offset hard shadows).
- **Creator Page (`Amaterasu106`):** Native notes-app layout with full uncropped creator artwork, `#hashtag` filters, interactive **Buy Me a Coffee** checklist note ([buymeacoffee.com/amaterasu_106](https://buymeacoffee.com/amaterasu_106)), and links to GitHub, ExpressiveCalc & FinTrack.
- **100% Offline & Private:** SQLite (WAL mode) local storage, **zero permissions**, Android 12+ backup rules, and clean start with no preloaded clutter.

## Download
Grab the latest signed APK from [Releases](https://github.com/Amaterasu106/Notely/releases/latest) (`Notely-v1.2.2.apk`, ~169 KB).

## Build From Source
Requires Android SDK platform 35 (`android.jar`), Java 21, `aapt2`, `d8`, and `apksigner`:
```bash
./build.sh
```
*(Signing keystore `build_tools/notely-release.jks` is gitignored — keep your own key locally.)*

## Support
If Notely helps organize your day, you can buy a coffee at **[buymeacoffee.com/amaterasu_106](https://buymeacoffee.com/amaterasu_106)**.

## License
MIT © 2026 [Amaterasu106](https://github.com/Amaterasu106)
