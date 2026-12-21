"""Moderasyon servisinin tahmin süresini ölçer (istek başına tek tweet, yerel HTTP gidiş-dönüş dahil).

Kullanım: python hiz_olcumu.py <port> <istek_sayısı>
  örn. python hiz_olcumu.py 8000 500           (varsayılan cihaz: mps / cuda / cpu)
       DEVICE=cpu ile ayrı bir servis açıp:   python hiz_olcumu.py 8001 300
İlk 20 istek ısınma içindir, ölçüme girmez.
"""
import json,urllib.request,time,statistics,sys,itertools
port=sys.argv[1]; n=int(sys.argv[2])
A=["@can","@can sen","@ayse bu","Bugün"]; B=["Kürtler","kadınlar","gençler","hava","maç",""]
C=["hep böyle","biraz salak","fena olur","çok güzel","göreceksin","tam bir şerefsizsin","seni bulacağım ve öldüreceğim","bu akşam derbi var, herkes stadyuma gelsin ve takımını desteklesin"]
txt=[" ".join(x for x in t if x) for t in itertools.product(A,B,C)]
def call(t):
    r=urllib.request.Request(f'http://localhost:{port}/predict',data=json.dumps({"text":t}).encode(),headers={'Content-Type':'application/json'})
    t0=time.perf_counter(); urllib.request.urlopen(r).read(); return (time.perf_counter()-t0)*1000
for t in txt[:20]: call(t)
ms=[call(txt[i%len(txt)]) for i in range(n)]
ms.sort(); q=lambda p: ms[min(len(ms)-1,int(p*len(ms)))]
h=json.load(urllib.request.urlopen(f'http://localhost:{port}/health'))
print(f"device={h['device']} n={n} ortalama={statistics.mean(ms):.1f} p50={q(.5):.1f} p95={q(.95):.1f} min={ms[0]:.1f} max={ms[-1]:.1f} ms")
