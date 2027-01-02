# Release scripts

Two steps run before any download link goes out, so no version ships without its archive:

1. `scripts/prep-release.sh` (in the workspace box, where the build files are): reads the version
   from `app/build.gradle.kts`, zips the source tree, downloads the live APK from the download page,
   checks the download against the site's published sha256, and writes `NOTE-<version>.md`.
2. `scripts/archive-drive.sh <version>` (in the tools box): uploads the source zip, the APK and the
   note to the app's Drive folder, skipping any file already there under that version's name.

The Drive folder for Lumi is `1WDjfFYnEsi4vmTzqu0HHvUWtwOx-kHAW`. GitHub is the primary archive and
this is the second copy; both are updated in the same pass as the build.
