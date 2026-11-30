// Service worker: deixa o OrçaPix funcionar offline e instalável como app
const CACHE = "orcapix-v1";
const ASSETS = ["./", "./index.html", "./manifest.json", "./icon.svg",
  "./qrcode.min.js", "./admin.html"];
self.addEventListener("install", e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(ASSETS)).then(() => self.skipWaiting())));
self.addEventListener("activate", e => e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));
self.addEventListener("fetch", e => {
  const url = e.request.url;
  if (url.includes("keys.json")) return; // licenças sempre da rede
  e.respondWith(caches.match(e.request).then(r => r || fetch(e.request)));
});
