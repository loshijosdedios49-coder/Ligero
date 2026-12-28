// SPDX-License-Identifier: GPL-3.0-or-later

package main

import (
	"slices"
	"testing"

	apfs "github.com/blacktop/go-apfs"
	"github.com/blacktop/go-apfs/types"
)

func TestPruneLocalizations(t *testing.T) {
	dir := func(n string) apfs.Entry { return apfs.Entry{Name: n, Type: uint16(types.DT_DIR)} }
	reg := func(n string) apfs.Entry { return apfs.Entry{Name: n, Type: uint16(types.DT_REG)} }
	keep := parseLiteLanguages("es")
	in := []apfs.Entry{dir("Base.lproj"), dir("en.lproj"), dir("es.lproj"), dir("es_419.lproj"),
		dir("Spanish.lproj"), dir("fr.lproj"), dir("ja.lproj"), dir("zh_Hans.lproj"), reg("Info.plist"),
		reg("de.lproj")}
	got := pruneLocalizations(slices.Clone(in), keep)
	var names []string
	for _, e := range got {
		names = append(names, e.Name)
	}
	want := []string{"Base.lproj", "en.lproj", "es.lproj", "es_419.lproj", "Spanish.lproj", "Info.plist", "de.lproj"}
	if !slices.Equal(names, want) {
		t.Fatalf("got %v want %v", names, want)
	}
	// A bundle with only other languages keeps all of them.
	only := []apfs.Entry{dir("fr.lproj"), dir("ja.lproj")}
	if got := pruneLocalizations(slices.Clone(only), keep); len(got) != 2 {
		t.Fatalf("pruned a bundle to nothing: %v", got)
	}
	if parseLiteLanguages("  ") != nil {
		t.Fatal("empty spec must disable lite")
	}
	if !parseLiteLanguages("pt-BR")["pt_BR"] {
		t.Fatal("pt-BR should map to pt_BR")
	}
}
