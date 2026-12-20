"""ELECTRA modeli ön işlemesi: eğitimdeki clean_text (Aslı'nın notebook'u, HÜCRE 5) ile BİREBİR aynı olmalı.

Kaynak: eğitim notebook'undaki clean_text (HÜCRE 5). Model bu çıktıyla eğitildi
(egitim_bilgisi.json -> "metin_sutunu": "clean_text"). Model cased olsa da metin küçük harfe çevrilir,
çünkü eğitim verisi de öyleydi.
"""
import re
import unicodedata

import emoji


def clean_text(text):
    text = unicodedata.normalize("NFC", str(text))                     # 1) Unicode NFC
    text = re.sub(r"(?:https?://|www\.)\S+", " <url> ", text)            # 2) Linkler -> <url>
    text = re.sub(r"(?<!\w)@[\w.-]+", "@username", text)                 # 3) Kullanıcı adları -> @username
    text = re.sub(r"\[user\]", "@username", text, flags=re.I)            #    veride hazır gelen [USER] maskesi
    text = re.sub(r"([^\W\d_])\1{2,}", r"\1\1", text)                    # 4) 3+ tekrar eden harf -> 2
    text = emoji.demojize(text, language="tr")                           # 5) Emoji -> Türkçe açıklama
    text = text.replace("I", "ı").replace("İ", "i").lower()              # 6) Türkçe küçük harf
    return re.sub(r"\s+", " ", text).strip()                             # 7) Fazla boşluk
