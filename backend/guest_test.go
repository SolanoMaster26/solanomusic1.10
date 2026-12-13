package main

import (
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestParseVideoID(t *testing.T) {
	for in, want := range map[string]string{
		"https://youtu.be/dQw4w9WgXcQ?si=x":                  "dQw4w9WgXcQ",
		"Mira https://music.youtube.com/watch?v=dQw4w9WgXcQ": "dQw4w9WgXcQ",
		"https://youtube.com/shorts/dQw4w9WgXcQ":             "dQw4w9WgXcQ",
		"https://evil.com/watch?v=dQw4w9WgXcQ":               "",
		"hola": "",
	} {
		if got := parseVideoID(in); got != want {
			t.Errorf("%q: got %q want %q", in, got, want)
		}
	}
}

func TestGuestAdd(t *testing.T) {
	lookupVideo = func(string) (string, string, error) { return "Song", "Artist", nil }
	p, err := store.Create()
	if err != nil {
		t.Fatal(err)
	}
	post := func(kind string) int {
		r := httptest.NewRequest("POST", "/guest/"+p.Code, strings.NewReader(`{"link":"https://youtu.be/dQw4w9WgXcQ"}`))
		r.SetPathValue("code", p.Code)
		r.Header.Set("Content-Type", kind)
		w := httptest.NewRecorder()
		handleGuestAdd(w, r)
		return w.Code
	}
	if got := post("text/plain"); got != http.StatusUnsupportedMediaType {
		t.Fatal("text/plain accepted", got)
	}
	if got := post("application/json"); got != http.StatusOK || len(p.Playback.Queue) != 1 {
		t.Fatal("add failed", got, len(p.Playback.Queue))
	}
	p.HostOnlyControl = true
	if got := post("application/json"); got != http.StatusForbidden {
		t.Fatal("host-only ignored", got)
	}
}
