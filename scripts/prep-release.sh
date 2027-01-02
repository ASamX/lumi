#!/bin/bash
# Prepare the three Drive files for the version in app/build.gradle.kts.
# Run in the workspace box: zip, download the live APK, verify its hash, write the note.
set -euo pipefail
cd /workspace/lumi
V=$(sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts | head -1)
C=$(sed -n 's/.*versionCode = \(.*\)/\1/p' app/build.gradle.kts | head -1)
B=https://lumi.abdulrahman-s-darwish.workers.dev
ZIP=/tmp/lumi-$V-source.zip
APK=/tmp/lumi-$V.apk
NOTE=/tmp/NOTE-$V.md
rm -f "$ZIP" "$APK"
zip -q -r -9 "$ZIP" . -x './.gradle/*' -x './.kotlin/*' -x './build/*' -x '*/build/*' -x './.git/*' \
  -x './app/google-services.json' -x './web/public/*.apk' -x './web/public/*.apk.sha256'
curl -fsSL "$B/lumi-$V.apk" -o "$APK"
WANT=$(curl -fsSL "$B/lumi-$V.apk.sha256" | awk '{print $1}')
GOT=$(sha256sum "$APK" | awk '{print $1}')
if [ "$WANT" != "$GOT" ]; then echo "HASH MISMATCH: site $WANT vs download $GOT"; exit 1; fi
SIZE=$(stat -c%s "$APK")
{
  echo "# Lumi $V"
  echo
  echo "Built from commit $(git -C /workspace/lumi rev-parse --short HEAD 2>/dev/null || echo 'the tree that was pushed') on ASamX/lumi main (versionCode $C, versionName $V)."
  echo "APK sha256 $GOT, $SIZE bytes. Signed with the same release key as 0.1.3 onwards."
  echo
  echo "Source zip: this archive, the working tree at that commit. Build inputs not included:"
  echo "app/google-services.json (written from a CI secret at build time) and the published APKs"
  echo "under web/public/ (they are on the download page and in this folder). Nothing else is excluded."
} > "$NOTE"
echo "prepared: $ZIP ($(stat -c%s "$ZIP") bytes)  $APK ($SIZE bytes, sha256 $GOT)  $NOTE"
