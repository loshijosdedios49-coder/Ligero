#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Gives this fork its own identity, as TRADEMARKS.md requires of any changed version:
# app name "Ligero", Android/Java package dev.ligero.panel, and its own icon.
# Idempotent: running it twice changes nothing more.
set -eu
cd "$(dirname "$0")/.."
[ -d app/src/dev/idroid/panel ] && { mkdir -p app/src/dev/ligero; git mv app/src/dev/idroid/panel app/src/dev/ligero/panel 2>/dev/null || mv app/src/dev/idroid/panel app/src/dev/ligero/panel; }
files=$(grep -rlI -e 'dev\.idroid\.panel' -e 'dev/idroid/panel' -e 'dev_idroid_panel' --exclude-dir=.git --exclude=TRADEMARKS.md --exclude=rebrand-ligero.sh . || true)
for f in $files; do
  sed -i -e 's/dev\.idroid\.panel/dev.ligero.panel/g' -e 's#dev/idroid/panel#dev/ligero/panel#g' \
         -e 's/dev_idroid_panel/dev_ligero_panel/g' "$f"
done
sed -i 's/android:label="iDroid"/android:label="Ligero"/' app/AndroidManifest.xml
