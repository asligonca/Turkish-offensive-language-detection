"""
TypeSafe Jev ile TCK'ya göre offensive / not_offensive etiketleme.
(Sürüm 2: 22151-31471 partisinde ekipçe kararlaştırılan kurallarla güncellendi.)

Kurulum:
    pip install typesafe-sdk          # Python 3.10+
    Anahtarı scriptle aynı klasördeki .env dosyasına yaz:
        TYPESAFE_API_KEY=anahtarın

Çalıştırma:
    py label_offensive_jev.py
    (varsayılan girdi: tr_offensive_raw.csv
     varsayılan çıktı: tr_offensive_jev.csv
     istersen: py label_offensive_jev.py girdi.csv cikti.csv
     sadece bir aralık: py label_offensive_jev.py girdi.csv cikti.csv 22151 31471)

Etiketleme mantığı (TCK'ya göre):
- Model her mesaja tek bir "madde" kategorisi verir:
    tck106_tehdit    : bir kişiye tehdit (TCK 106)
    tck125_sovme     : belirli bir kişiye sövme / aşağılama (TCK 125)
    tck125_isnat     : belirli bir kişiye onur kırıcı somut fiil/olgu isnadı (TCK 125)
    tck216_asagilama : halkın bir kesimini veya dini değerlerini aşağılama (TCK 216)
    hedefsiz_kufur   : kimseye yönelmeyen küfür ("amk yine yağmur")
    yok              : bunların hiçbiri
- İlk dört kategori -> jev_etiket = offensive, son ikisi -> not_offensive.
- Ekip kuralları:
    * Alıntılanan / aktarılan hakaret ve tehditler (haber, mahkeme, anekdot, dizi
      repliği) doğrudan söylenmiş gibi etiketlenir. Alıntı tehditler ayrıca
      jev_alinti_tehdit.csv'ye yazılır (ekip elle okuyup karar verecek).
    * Kimsenin gerçekten söylemediği varsayımsal/hiciv kalıbındaki tehdit sözü
      ve sevgi/şaka ifadesi olan "ölürsen seni gebertirim" tehdit DEĞİLDİR.
    * Takım, parti, kurum, kanal ve siyasi/ideolojik gruplar 216 hedefi değildir.
    * "Siz" diye hitap edilen muhataplara ve dizi/film karakterlerine yönelik
      aşağılayıcı sözler sövmedir.
    * Kimseye yönelmeyen şaka/koşullu tehditler ("uyandıran olursa gebertirim")
      şimdilik tck106_tehdit (açık konu, ekip karar verince güncellenecek).
- Düşük güvenli satırlar jev_belirsiz.csv'ye yazılır (ekip elle bakacak).
- Bu bir hukuki değerlendirme değildir; metnin içeriğine göre otomatik etikettir.

- Orijinal sütunlar aynen kalır; sonuna jev_etiket, jev_madde, jev_olasilik,
  jev_guven, jev_alinti eklenir.
- İlerleme jev_tck2_ilerleme.csv dosyasına parça parça yazılır; iş yarıda kesilirse
  aynı komutu tekrar çalıştırınca kaldığı yerden devam eder. (Eski kurallarla
  oluşan jev_tck_ilerleme.csv bu sürüm tarafından kullanılmaz.)
- Sonda sample_group ile karşılaştırma yapar ve farklıları jev_farklar.csv'ye yazar.
"""
import asyncio
import csv
import os
import sys

from typesafe_sdk import (
    AsyncTypeSafeClient,
    Choice,
    RetryPolicy,
    TypeSafeAuthenticationError,
    TypeSafeError,
)

csv.field_size_limit(sys.maxsize)


def load_dotenv(path=".env"):
    """Scriptin yanındaki .env dosyasından TYPESAFE_API_KEY vb. değerleri okur."""
    p = os.path.join(os.path.dirname(os.path.abspath(__file__)), path)
    if not os.path.exists(p):
        return
    with open(p, encoding="utf-8-sig") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            k = k.strip().removeprefix("export ").strip()
            v = v.strip().strip('"').strip("'")
            os.environ.setdefault(k, v)


load_dotenv()

MODEL = "jev-1.13.0"        # sabit sürüm
MAX_IN_FLIGHT = 20          # aynı anda en fazla istek
STARTS_PER_SECOND = 19      # hesap limiti 1200 istek/dk = 20/sn; biraz altında kal
CHUNK = 500                 # her parçadan sonra ilerleme dosyasına yaz
PROGRESS = "jev_tck2_ilerleme.csv"
BELIRSIZ_ESIK = 0.6         # jev_guven bunun altındaysa jev_belirsiz.csv'ye yaz

# Bu kategoriler offensive sayılır; diğerleri not_offensive.
OFFENSIVE_MADDE = {"tck125_sovme", "tck125_isnat", "tck106_tehdit", "tck216_asagilama"}

# Etiketleme kuralları, TCK 106, 125 ve 216'ya göre yazıldı (ekip kararlarıyla).
QUESTIONS = {
    "madde": Choice(
        instructions=(
            "message is a Turkish tweet or Ekşi Sözlük entry. "
            "@username and #username are anonymized placeholders for real, "
            "identifiable people; treat them as a specific target person. "
            "Classify the expression in message according to the Turkish Penal "
            "Code (TCK). Read the whole message and judge its meaning, not "
            "single keywords. If an insult or threat is quoted or reported "
            "(news, court, anecdote, TV-show or film dialogue), classify the "
            "quoted insult or threat as if it were said directly. A threat "
            "phrase inside a hypothetical or satirical pattern that nobody "
            "actually said, or used as an affectionate expression (e.g. "
            "'ölürsen seni gebertirim' said out of love), is NOT a threat. "
            "If several categories apply, pick the first matching one in this "
            "order: tck106_tehdit, tck125_sovme, tck125_isnat, "
            "tck216_asagilama, hedefsiz_kufur, yok."
        ),
        criteria={
            "tck106_tehdit": (
                "TCK 106 (tehdit): threatens a person or their relatives with harm "
                "to life, body, sexual integrity or property, e.g. 'seni "
                "gebertirim', 'evini yakarım', 'kafanı kırarım', \"Sanık ona "
                "'seni öldüreceğim' dedi\". Joking or conditional threats aimed "
                "at whoever does something ('uyandıran olursa gebertirim', "
                "'gülmeyin gebertirim') also count as tck106_tehdit."
            ),
            "tck125_sovme": (
                "TCK 125 (hakaret, sövme): swearing at or degrading an "
                "identifiable person (a @username, 'sen', the addressees as "
                "'siz', a named person, a public figure, an official, or a TV/film "
                "character) with words that attack their honour and dignity, e.g. "
                "'gerizekalı', 'şerefsiz', 'orospu çocuğu', 'piç', 'salak mısınız', "
                "sexual insults, 'Allah belanı versin' said to someone. "
                "Mere rude, impolite or harsh criticism ('çok kötü bir "
                "belediye başkanı', 'yalan söylüyorsun') is NOT sövme."
            ),
            "tck125_isnat": (
                "TCK 125 (hakaret, isnat): attributes to an identifiable person "
                "a concrete act or fact that damages their honour and reputation, "
                "stated as fact without evidence or context, e.g. '@username "
                "rüşvet alıyor', 'Ayşe mağazadan sürekli kıyafet çalıyor'. "
                "Factual news reporting of an official accusation is NOT isnat."
            ),
            "tck216_asagilama": (
                "TCK 216: publicly degrades a section of the people because of "
                "social class, race, ethnicity, religion, sect, gender or region "
                "(e.g. slurs or contempt towards Kurds, Armenians, Alevis, "
                "Syrians, Roma, women, LGBT people as a group), incites hatred or "
                "hostility against such a group, or degrades religious values "
                "held by a section of the people. Sports teams and their fans, "
                "political parties, institutions, TV channels and political or "
                "ideological groups (e.g. Kemalists, the opposition, Zionists, "
                "PKK supporters) are NOT sections of the people under TCK 216; "
                "if such a group is the only target, choose yok."
            ),
            "hedefsiz_kufur": (
                "Profanity not aimed at any person or group, used as an "
                "interjection or about objects/situations, e.g. 'amk yine yağmur "
                "yağıyor', 'siktir, otobüsü kaçırdım', 'bu dizi çok boktan'."
            ),
            "yok": (
                "None of the above: no insult, threat or profanity; criticism of "
                "ideas, ideologies, policies, parties, institutions, shows or "
                "products ('kahrolsun faşizm', 'salak bir uygulama'); insults "
                "aimed only at a team, party, institution or political/ideological "
                "group; self-description; affectionate or hypothetical threat "
                "phrases; descriptive or historical use of words like 'gavur'."
            ),
        },
    ),
    "alinti": Choice(
        instructions=(
            "Is the insult or threat in message quoted or reported from someone "
            "else (news, court, anecdote about what someone said, TV-show or "
            "film dialogue, song lyrics), rather than said directly by the "
            "writer to the target? If there is no insult or threat, answer hayir."
        ),
        criteria={
            "evet": "The insult/threat is quoted or reported from someone else.",
            "hayir": "Said directly by the writer, or there is no insult/threat.",
        },
    ),
}


async def classify(client, sem, i, row):
    await asyncio.sleep((i % CHUNK) / STARTS_PER_SECOND)
    async with sem:
        try:
            r = await client.system_one(
                state={"message": row["text"]}, questions=QUESTIONS
            )
        except TypeSafeAuthenticationError:
            raise  # yanlış anahtar: hepsi başarısız olur, dur
        except TypeSafeError as e:
            return {"row": row["row"], "jev_etiket": "", "jev_madde": "",
                    "jev_olasilik": "", "jev_guven": "", "jev_alinti": "",
                    "hata": type(e).__name__}
    a = r.choices["madde"]
    p_off = sum(a.probabilities.get(m, 0.0) for m in OFFENSIVE_MADDE)
    return {
        "row": row["row"],
        "jev_etiket": "offensive" if a.choice in OFFENSIVE_MADDE else "not_offensive",
        "jev_madde": a.choice,
        "jev_olasilik": round(p_off, 4),
        "jev_guven": round(a.confidence, 4),
        "jev_alinti": r.choices["alinti"].choice,
        "hata": "",
    }


def load_progress():
    done = {}
    if os.path.exists(PROGRESS):
        with open(PROGRESS, encoding="utf-8", newline="") as f:
            for r in csv.DictReader(f):
                if not r["hata"]:          # hatalı satırlar yeniden denenecek
                    done[r["row"]] = r
    return done


async def main(inp, out, lo=None, hi=None):
    with open(inp, encoding="utf-8-sig", newline="") as f:
        rd = csv.DictReader(f)
        fields = rd.fieldnames
        rows = list(rd)

    # İsteğe bağlı aralık: row sütunundaki DEĞERLERE göre (dosya sırasına göre değil)
    if lo is not None:
        rows = [r for r in rows if lo <= int(r["row"]) <= hi]

    done = load_progress()
    todo = [r for r in rows if r["row"] not in done]
    print(f"toplam {len(rows)}, bitmiş {len(done)}, kalan {len(todo)}")

    pfields = ["row", "jev_etiket", "jev_madde", "jev_olasilik", "jev_guven",
               "jev_alinti", "hata"]
    new_file = not os.path.exists(PROGRESS)
    sem = asyncio.Semaphore(MAX_IN_FLIGHT)
    retry = RetryPolicy(max_retries=5, backoff_max=20.0, timeout=120.0)

    async with AsyncTypeSafeClient(model=MODEL, retry=retry) as client:
        with open(PROGRESS, "a", encoding="utf-8", newline="") as pf:
            w = csv.DictWriter(pf, fieldnames=pfields)
            if new_file:
                w.writeheader()
            for s in range(0, len(todo), CHUNK):
                part = todo[s:s + CHUNK]
                res = await asyncio.gather(
                    *(classify(client, sem, i, r) for i, r in enumerate(part))
                )
                w.writerows(res)
                pf.flush()
                for r in res:
                    if not r["hata"]:
                        done[r["row"]] = r
                errs = sum(1 for r in res if r["hata"])
                print(f"{min(s + CHUNK, len(todo))}/{len(todo)} bitti, bu parçada hata: {errs}")

    # Birleştir: orijinal sütunlar + Jev sütunları
    extra = ["jev_etiket", "jev_madde", "jev_olasilik", "jev_guven", "jev_alinti"]
    with open(out, "w", encoding="utf-8-sig", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields + extra)
        w.writeheader()
        for r in rows:
            d = done.get(r["row"], {})
            w.writerow({**r, **{k: d.get(k, "") for k in extra}})

    # Doğrulama ve özet
    missing = [r["row"] for r in rows if r["row"] not in done]
    print(f"satır: {len(rows)}, etiketsiz kalan: {len(missing)}")

    ids = {r["row"] for r in rows}
    sayim = {}
    for k, d in done.items():
        if k in ids:
            sayim[d.get("jev_madde", "")] = sayim.get(d.get("jev_madde", ""), 0) + 1
    print("madde dağılımı:")
    for k, v in sorted(sayim.items(), key=lambda x: -x[1]):
        print(f"  {k}: {v}")

    # Ekip incelemesi için yan listeler
    text = {r["row"]: r["text"] for r in rows}
    alinti = [(k, d) for k, d in done.items() if k in ids
              and d.get("jev_madde") == "tck106_tehdit" and d.get("jev_alinti") == "evet"]
    with open("jev_alinti_tehdit.csv", "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(["row", "jev_madde", "jev_guven", "text"])
        for k, d in sorted(alinti, key=lambda x: int(x[0])):
            w.writerow([k, d["jev_madde"], d["jev_guven"], text[k]])
    print(f"alıntı tehdit: {len(alinti)} -> jev_alinti_tehdit.csv")

    belirsiz = [(k, d) for k, d in done.items() if k in ids
                and d.get("jev_guven") not in ("", None)
                and float(d["jev_guven"]) < BELIRSIZ_ESIK]
    with open("jev_belirsiz.csv", "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(["row", "jev_madde", "jev_guven", "text"])
        for k, d in sorted(belirsiz, key=lambda x: int(x[0])):
            w.writerow([k, d["jev_madde"], d["jev_guven"], text[k]])
    print(f"belirsiz (güven < {BELIRSIZ_ESIK}): {len(belirsiz)} -> jev_belirsiz.csv")

    MAP = {"offensive_candidate": "offensive", "control": "not_offensive"}
    diff = [r for r in rows if r["row"] in done
            and MAP.get(r["sample_group"]) != done[r["row"]]["jev_etiket"]]
    print(f"sample_group ile farklı: {len(diff)}")
    print("  offensive_candidate -> not_offensive:",
          sum(r["sample_group"] == "offensive_candidate" for r in diff))
    print("  control -> offensive:",
          sum(r["sample_group"] == "control" for r in diff))
    with open("jev_farklar.csv", "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(["row", "sample_group", "jev_etiket", "jev_madde",
                    "jev_olasilik", "text"])
        for r in diff:
            d = done[r["row"]]
            w.writerow([r["row"], r["sample_group"], d["jev_etiket"],
                        d.get("jev_madde", ""), d["jev_olasilik"], r["text"]])


if __name__ == "__main__":
    inp = sys.argv[1] if len(sys.argv) > 1 else "tr_offensive_raw.csv"
    out = sys.argv[2] if len(sys.argv) > 2 else "tr_offensive_jev.csv"
    lo = hi = None
    if len(sys.argv) > 4:
        lo, hi = int(sys.argv[3]), int(sys.argv[4])
    if not os.path.exists(inp):
        sys.exit(f"girdi bulunamadı: {inp}\nkullanım: py label_offensive_jev.py "
                 "girdi.csv cikti.csv [baslangic_row bitis_row]")
    with open(inp, encoding="utf-8-sig", newline="") as f:
        cols = csv.DictReader(f).fieldnames or []
    need = {"row", "text", "sample_group"}
    if not need <= set(cols):
        sys.exit(f"eksik sütun: {need - set(cols)}")
    if not os.environ.get("TYPESAFE_API_KEY"):
        sys.exit("TYPESAFE_API_KEY bulunamadı: .env dosyasına TYPESAFE_API_KEY=anahtarın yaz")
    asyncio.run(main(inp, out, lo, hi))
