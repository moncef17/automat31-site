const V='caisse-v3';
const SHELL=['./','./index.html','./manifest.webmanifest','./icon-192.png','./icon-512.png','./icon-maskable.png',
  ...['barlow-500','barlow-600','barlow-700','barlow-cond-600','barlow-cond-700','plex-ar-500','plex-ar-700'].map(f=>'./fonts/'+f+'.woff2')];
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(SHELL)).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==V).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{
  const r=e.request; if(r.method!=='GET') return;
  const u=new URL(r.url);
  if(u.origin===location.origin){
    // réseau d'abord pour la page (mises à jour), cache si hors ligne
    e.respondWith(fetch(r,{cache:'no-cache'}).then(res=>{const cp=res.clone(); caches.open(V).then(c=>c.put(r,cp)); return res}).catch(()=>caches.match(r).then(m=>m||caches.match('./index.html'))));
  } else if(u.host.includes('fonts.g')){
    e.respondWith(caches.match(r).then(m=>m||fetch(r).then(res=>{const cp=res.clone(); caches.open(V).then(c=>c.put(r,cp)); return res})));
  }
});
