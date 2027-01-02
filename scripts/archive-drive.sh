#!/bin/bash
# Upload the prepared release files to the app's Drive folder. Versioned names, so a file that is
# already there is the right one: it is skipped rather than duplicated.
# Run in the tools box, after prep-release.sh in the workspace box.
set -euo pipefail
FOLDER=1WDjfFYnEsi4vmTzqu0HHvUWtwOx-kHAW
V=$1
EXISTING=$(tools google-drive search --query "'$FOLDER' in parents and trashed = false" --limit 100 --json)
for F in "/tmp/lumi-$V-source.zip" "/tmp/lumi-$V.apk" "/tmp/NOTE-$V.md"; do
  NAME=$(basename "$F")
  if echo "$EXISTING" | jq -e --arg n "$NAME" '.files[] | select(.name==$n)' >/dev/null; then
    echo "already there: $NAME"
    continue
  fi
  case "$NAME" in
    *.zip) MIME=application/zip ;;
    *.apk) MIME=application/vnd.android.package-archive ;;
    *.md)  MIME=text/markdown ;;
    *)     MIME=application/octet-stream ;;
  esac
  tools google-drive upload --file-path "$F" --name "$NAME" --mime-type "$MIME" --parent-id "$FOLDER" --json \
    | jq -r '"uploaded: " + .file.name + " (" + (.file.size|tostring) + " bytes)"'
done
echo "--- in the folder for $V:"
tools google-drive search --query "'$FOLDER' in parents and trashed = false" --limit 100 --json \
  | jq -r --arg v "$V" '.files[] | select(.name|contains($v)) | "\(.name) \(.size)"'
