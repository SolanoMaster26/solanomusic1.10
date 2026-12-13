package main

// Guest page: anyone who scans the party QR can add a song from a browser,
// without installing anything and without taking one of the member slots.

import (
	"encoding/json"
	"fmt"
	"html/template"
	"mime"
	"net/http"
	"net/url"
	"regexp"
	"strings"
	"time"

	"github.com/KabirSinghBhatia/SolanoMusic/backend/codes"
	"github.com/KabirSinghBhatia/SolanoMusic/backend/party"
)

var guestLimiter = newIPRateLimiter(time.Minute, 6, 10000)

var videoIDPattern = regexp.MustCompile(`^[A-Za-z0-9_-]{11}$`)

var linkPattern = regexp.MustCompile(`https://\S+`)

// parseVideoID reads a YouTube or YouTube Music link, also when it arrives
// inside the text a "Share" button produces. Returns "" for anything else.
func parseVideoID(text string) string {
	u, err := url.Parse(linkPattern.FindString(strings.TrimSpace(text)))
	if err != nil {
		return ""
	}
	id := ""
	switch strings.ToLower(u.Hostname()) {
	case "youtu.be":
		id = strings.Trim(u.Path, "/")
	case "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com":
		if u.Path == "/watch" {
			id = u.Query().Get("v")
		} else if rest, ok := strings.CutPrefix(u.Path, "/shorts/"); ok {
			id = strings.Trim(rest, "/")
		}
	}
	if !videoIDPattern.MatchString(id) {
		return ""
	}
	return id
}

// lookupVideo asks YouTube's public oEmbed for a title and channel. A variable
// so tests need no network.
var lookupVideo = func(id string) (string, string, error) {
	client := &http.Client{Timeout: 8 * time.Second}
	res, err := client.Get("https://www.youtube.com/oembed?format=json&url=" +
		url.QueryEscape("https://www.youtube.com/watch?v="+id))
	if err != nil {
		return "", "", err
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		return "", "", fmt.Errorf("oembed status %d", res.StatusCode)
	}
	var data struct {
		Title  string `json:"title"`
		Author string `json:"author_name"`
	}
	if err := json.NewDecoder(res.Body).Decode(&data); err != nil {
		return "", "", err
	}
	return data.Title, strings.TrimSuffix(data.Author, " - Topic"), nil
}

var guestTemplate = template.Must(template.New("guest").Parse(`<!DOCTYPE html>
<html lang="es"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Fiesta {{.}} · SolanoMusic</title>
<style>
body{font-family:system-ui,sans-serif;background:#111;color:#eee;max-width:26rem;margin:auto;padding:1.5rem}
input,button{box-sizing:border-box;width:100%;font-size:1rem;padding:.8rem;margin:.4rem 0;border-radius:.6rem;border:1px solid #444}
input{background:#1c1c1c;color:#eee}button{background:#1db954;color:#000;font-weight:700;border:0}
</style></head><body>
<h1>Pon tu canción</h1><p>Fiesta <b>{{.}}</b>. Pega un enlace de YouTube o YouTube Music.</p>
<form id="f">
<input id="name" maxlength="30" placeholder="Tu nombre">
<input id="link" required placeholder="https://music.youtube.com/watch?v=…">
<button>Agregar a la cola</button>
</form><p id="msg" role="status"></p>
<script>
const f=document.getElementById('f'),msg=document.getElementById('msg'),link=document.getElementById('link');
f.onsubmit=async e=>{e.preventDefault();const b=f.querySelector('button');b.disabled=true;msg.textContent='Enviando…';
try{const r=await fetch(location.pathname,{method:'POST',headers:{'Content-Type':'application/json'},
body:JSON.stringify({name:document.getElementById('name').value,link:link.value})});
const d=await r.json();msg.textContent=d.message;if(r.ok)link.value='';}
catch(_){msg.textContent='Sin conexión. Intenta de nuevo.';}b.disabled=false;};
</script></body></html>`))

func handleGuestPage(w http.ResponseWriter, r *http.Request) {
	code := codes.Normalise(r.PathValue("code"))
	if store.Find(code) == nil {
		http.Error(w, "Esta fiesta ya no existe.", http.StatusNotFound)
		return
	}
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	_ = guestTemplate.Execute(w, code)
}

func handleGuestAdd(w http.ResponseWriter, r *http.Request) {
	// JSON only, so another website cannot post here without a CORS preflight.
	if kind, _, _ := mime.ParseMediaType(r.Header.Get("Content-Type")); kind != "application/json" {
		jsonError(w, http.StatusUnsupportedMediaType, "json_only", "Solicitud no válida.")
		return
	}
	if !guestLimiter.Allow(clientIP(r)) {
		jsonError(w, http.StatusTooManyRequests, "rate_limited", "Espera un minuto antes de agregar más.")
		return
	}
	var req struct {
		Name string `json:"name"`
		Link string `json:"link"`
	}
	if !decodeJSONBody(w, r, &req) {
		return
	}
	p := store.Find(codes.Normalise(r.PathValue("code")))
	if p == nil {
		jsonError(w, http.StatusNotFound, "no_such_party", "Esta fiesta ya no existe.")
		return
	}
	id := parseVideoID(req.Link)
	if id == "" {
		jsonError(w, http.StatusUnprocessableEntity, "bad_link", "Ese no parece un enlace de YouTube.")
		return
	}
	// Outside the lock: this goes over the network.
	title, artist, err := lookupVideo(id)
	if err != nil {
		jsonError(w, http.StatusBadGateway, "lookup_failed", "No pude leer ese video. Prueba con otro.")
		return
	}
	track := party.TrackFromWire(map[string]interface{}{"videoId": id, "title": title, "artist": artist})

	p.Lock()
	defer p.Unlock()
	// The host's "only I control" covers guests too.
	if p.HostOnlyControl {
		jsonError(w, http.StatusForbidden, "host_only", "El anfitrión cerró la cola.")
		return
	}
	before := p.Playback.QueueSeq
	if ok, _ := p.Playback.AddUpcoming(nil, []*party.Track{track}, false); !ok {
		jsonError(w, http.StatusConflict, "queue_full", "La cola está llena.")
		return
	}
	p.Touch()
	if p.Playback.QueueSeq != before {
		hubInst.Broadcast(p.Code, queueFrame(p), "")
		hubInst.Broadcast(p.Code, stateFrame(p), "")
	}
	name := []rune(strings.TrimSpace(req.Name))
	if len(name) > 30 {
		name = name[:30]
	}
	by := ""
	if len(name) > 0 {
		by = ", " + string(name)
	}
	jsonResponse(w, http.StatusOK, map[string]string{"message": fmt.Sprintf("Listo%s: «%s» está en la cola.", by, title)})
}
