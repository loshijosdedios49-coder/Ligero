// SPDX-License-Identifier: GPL-3.0-or-later

// Lite profile (iDroid Lite fork): install-time trimming for phones with little storage.
//
// Every bundle in the System volume and the cryptexes carries one <lang>.lproj directory per
// language iOS ships, ~40 of them. A bundle that misses the user's language falls back to its
// development region (en / English / Base), so the others can be left out of the root without
// any code change in the guest. On the phone's firmware this is roughly 1.5-2.5 GB of the
// unpacked root, depending on the build.

package main

import (
	"slices"
	"strings"

	apfs "github.com/blacktop/go-apfs"
	"github.com/blacktop/go-apfs/types"
)

// liteLanguages is nil unless `fwprep install -lite-languages` was given.
var liteLanguages map[string]bool

// Kept whatever the user asks: the development regions bundles fall back to.
var liteAlwaysKeep = []string{"Base", "en", "English", "en_US", "en_GB"}

// parseLiteLanguages turns "es,pt-BR" into the set of .lproj base names to keep. A language
// keeps its regional variants too (es keeps es_419, es_ES, es_MX and Spanish).
func parseLiteLanguages(spec string) map[string]bool {
	spec = strings.TrimSpace(spec)
	if spec == "" {
		return nil
	}
	keep := map[string]bool{}
	for _, l := range liteAlwaysKeep {
		keep[l] = true
	}
	for _, l := range strings.Split(spec, ",") {
		l = strings.ReplaceAll(strings.TrimSpace(l), "-", "_")
		if l != "" {
			keep[l] = true
		}
	}
	return keep
}

// legacyNames are the pre-ISO localization names some older bundles still use.
var legacyNames = map[string]string{
	"Spanish": "es", "French": "fr", "German": "de", "Italian": "it", "Japanese": "ja",
	"Dutch": "nl", "Portuguese": "pt", "English": "en",
}

// keepLocalization reports whether `<name>.lproj` stays.
func keepLocalization(name string, keep map[string]bool) bool {
	if keep[name] {
		return true
	}
	if iso, ok := legacyNames[name]; ok && keep[iso] {
		return true
	}
	// A kept language keeps its regions and scripts: es -> es_419, zh -> zh_Hans.
	if i := strings.IndexAny(name, "_-"); i > 0 && keep[name[:i]] {
		return true
	}
	return false
}

// pruneLocalizations drops the .lproj directories of languages not kept. Only directories are
// touched; a bundle with no kept localization at all keeps everything, so nothing is left
// without strings.
func pruneLocalizations(entries []apfs.Entry, keep map[string]bool) []apfs.Entry {
	anyKept, anyLproj := false, false
	for _, e := range entries {
		if base, ok := strings.CutSuffix(e.Name, ".lproj"); ok && e.Type == uint16(types.DT_DIR) {
			anyLproj = true
			if keepLocalization(base, keep) {
				anyKept = true
			}
		}
	}
	if !anyLproj || !anyKept {
		return entries
	}
	return slices.DeleteFunc(entries, func(e apfs.Entry) bool {
		base, ok := strings.CutSuffix(e.Name, ".lproj")
		return ok && e.Type == uint16(types.DT_DIR) && !keepLocalization(base, keep)
	})
}
