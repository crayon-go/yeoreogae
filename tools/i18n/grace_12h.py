# 2026-12-11: 새 사용자 광고 없는 기간 24시간 → 12시간 (사용자 결정). 앱 FAQ a12(14개 언어)와
# 스토어 자세한 설명(listing.md ko·en + store/i18n/*.json 13개)의 '첫날' 문구를 '처음 12시간'으로.
# 사용: python3 -I tools/i18n/grace_12h.py  (바꿀 문장이 정확히 하나씩 있어야 함, 없으면 멈춘다)
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

FAQ = {  # values 폴더: (예전, 새)
    "values": ("during your first day (or first 5 opens)", "during your first 12 hours (or first 5 opens)"),
    "values-ko": ("처음 쓰는 하루(또는 처음 5번)", "처음 쓰는 12시간(또는 처음 5번)"),
    "values-ja": ("使い始めの1日間（または最初の5回）", "使い始めの12時間（または最初の5回）"),
    "values-zh-rTW": ("使用的第一天 (或前 5 次)", "使用的前 12 小時 (或前 5 次)"),
    "values-es": ("durante tu primer día (o tus primeras 5 aperturas)", "durante tus primeras 12 horas (o tus primeras 5 aperturas)"),
    "values-pt-rBR": ("no seu primeiro dia (ou nas 5 primeiras aberturas)", "nas suas primeiras 12 horas (ou nas 5 primeiras aberturas)"),
    "values-de": ("am ersten Tag (oder bei den ersten 5 Öffnungen)", "in den ersten 12 Stunden (oder bei den ersten 5 Öffnungen)"),
    "values-fr": ("pendant votre premier jour (ou vos 5 premières ouvertures)", "pendant vos 12 premières heures (ou vos 5 premières ouvertures)"),
    "values-it": ("il primo giorno (o le prime 5 aperture)", "nelle prime 12 ore (o le prime 5 aperture)"),
    "values-ru": ("в первый день (или первые 5 открытий)", "в первые 12 часов (или первые 5 открытий)"),
    "values-in": ("pada hari pertama (atau 5 kali pertama membuka)", "pada 12 jam pertama (atau 5 kali pertama membuka)"),
    "values-vi": ("trong ngày đầu tiên (hoặc 5 lần mở đầu tiên)", "trong 12 giờ đầu tiên (hoặc 5 lần mở đầu tiên)"),
    "values-th": ("ในวันแรก (หรือการเปิด 5 ครั้งแรก)", "ใน 12 ชั่วโมงแรก (หรือการเปิด 5 ครั้งแรก)"),
    "values-tr": ("İlk gününde (veya ilk 5 açılışta)", "İlk 12 saatte (veya ilk 5 açılışta)"),
}

LISTING = {  # store/i18n/<코드>.json 의 full, listing.md 의 ko·en
    "ko": ("처음 하루와 새 알림이 온 공간", "처음 12시간과 새 알림이 온 공간"),
    "en": ("No ads on your first day,", "No ads in your first 12 hours,"),
    "de-DE": ("Keine Werbung am ersten Tag,", "Keine Werbung in den ersten 12 Stunden,"),
    "es-419": ("Sin anuncios el primer día,", "Sin anuncios las primeras 12 horas,"),
    "fr-FR": ("Pas de publicité le premier jour,", "Pas de publicité pendant les 12 premières heures,"),
    "id": ("Tanpa iklan di hari pertama,", "Tanpa iklan di 12 jam pertama,"),
    "it-IT": ("Nessun annuncio il primo giorno,", "Nessun annuncio nelle prime 12 ore,"),
    "ja-JP": ("使い始めの1日、", "使い始めの12時間、"),
    "pt-BR": ("Sem anúncios no primeiro dia,", "Sem anúncios nas primeiras 12 horas,"),
    "ru-RU": ("Без рекламы в первый день,", "Без рекламы в первые 12 часов,"),
    "th": ("ไม่มีโฆษณาในวันแรก", "ไม่มีโฆษณาใน 12 ชั่วโมงแรก"),
    "tr-TR": ("İlk gün, yeni bildirimi", "İlk 12 saatte, yeni bildirimi"),
    "vi": ("Không có quảng cáo trong ngày đầu tiên,", "Không có quảng cáo trong 12 giờ đầu tiên,"),
    "zh-TW": ("使用的第一天、", "使用的前 12 小時、"),
}


def swap(text, old, new, where):
    n = text.count(old)
    assert n >= 1, f"{where}: 못 찾음 {old!r}"
    return text.replace(old, new)


res = ROOT / "app/src/main/res"
for folder, (old, new) in FAQ.items():
    hits = 0
    for f in (res / folder).glob("strings*.xml"):
        s = f.read_text(encoding="utf-8")
        m = re.search(r'<string name="settings_faq_a12">.*?</string>', s)
        if not m:
            continue
        s = s[:m.start()] + swap(m.group(0), old, new, folder) + s[m.end():]
        f.write_text(s, encoding="utf-8")
        hits += 1
    assert hits == 1, folder

for f in sorted((ROOT / "store/i18n").glob("*.json")):
    code = f.stem
    d = json.loads(f.read_text(encoding="utf-8"))
    d["full"] = swap(d["full"], *LISTING[code], code)
    assert len(d["full"]) <= 4000
    f.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

p = ROOT / "store/listing.md"
s = p.read_text(encoding="utf-8")
s = swap(s, *LISTING["ko"], "listing ko")
s = swap(s, *LISTING["en"], "listing en")
s = swap(s, "설치 후 24시간 또는 처음 5번 열기는 광고 없음", "설치 후 12시간(2026-12-11, 전에는 24시간) 또는 처음 5번 열기는 광고 없음", "listing 규칙")
p.write_text(s, encoding="utf-8")
print("ok", len(FAQ), "faq,", len(LISTING), "listing")
