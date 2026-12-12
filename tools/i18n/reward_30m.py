# 2026-12-12: 보상형 광고 보상을 '처음 1시간, 그날 두 번째부터 자정까지' → '볼 때마다 30분' 으로 (사용자 결정).
# 앱 FAQ a13(14개 언어), 안 쓰게 된 자정 문구 2개 삭제, 스토어 자세한 설명(listing.md ko·en + store/i18n/*.json 13개)을 바꾼다.
# 사용: python3 -I tools/i18n/reward_30m.py  (바꿀 문장이 꼭 있어야 함, 없으면 멈춘다)
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

FAQ = {  # values 폴더: (예전 앞 두 문장, 새 한 문장)
    "values": ("Watch an ad to the end and no ads appear when you open spaces for 1 hour. Watch a second one that day and you\\'re ad-free until midnight.",
               "Watch an ad to the end and no ads appear when you open spaces for 30 minutes."),
    "values-ko": ("광고를 한 번 끝까지 보면 1시간 동안 공간을 열 때 광고가 나오지 않아요. 그날 두 번째로 보면 밤 12시까지 광고 없이 쓸 수 있어요.",
                  "광고를 한 번 끝까지 보면 30분 동안 공간을 열 때 광고가 나오지 않아요."),
    "values-de": ("Sieh dir eine Werbung bis zum Ende an, dann erscheint 1 Stunde lang keine Werbung beim Öffnen von Bereichen. Siehst du am selben Tag eine zweite, bist du bis Mitternacht werbefrei.",
                  "Sieh dir eine Werbung bis zum Ende an, dann erscheint 30 Minuten lang keine Werbung beim Öffnen von Bereichen."),
    "values-es": ("Mira un anuncio hasta el final y durante 1 hora no verás anuncios al abrir espacios. Si ves un segundo ese mismo día, no tendrás anuncios hasta la medianoche.",
                  "Mira un anuncio hasta el final y durante 30 minutos no verás anuncios al abrir espacios."),
    "values-fr": ("Regardez une publicité jusqu\\'au bout et aucune publicité ne s\\'affiche à l\\'ouverture des espaces pendant 1 heure. Regardez-en une deuxième le même jour et vous êtes tranquille jusqu\\'à minuit.",
                  "Regardez une publicité jusqu\\'au bout et aucune publicité ne s\\'affiche à l\\'ouverture des espaces pendant 30 minutes."),
    "values-in": ("Tonton satu iklan sampai selesai dan tidak ada iklan saat membuka ruang selama 1 jam. Tonton yang kedua pada hari yang sama dan Anda bebas iklan sampai tengah malam.",
                  "Tonton satu iklan sampai selesai dan tidak ada iklan saat membuka ruang selama 30 menit."),
    "values-it": ("Guarda un annuncio fino alla fine e per 1 ora non vedrai annunci quando apri gli spazi. Guardane un secondo nello stesso giorno e resti senza annunci fino a mezzanotte.",
                  "Guarda un annuncio fino alla fine e per 30 minuti non vedrai annunci quando apri gli spazi."),
    "values-ja": ("広告を最後まで見ると、1時間スペースを開くときに広告が表示されません。その日2回目に見ると、深夜0時まで広告なしで使えます。",
                  "広告を最後まで見ると、30分間スペースを開くときに広告が表示されません。"),
    "values-pt-rBR": ("Assista a um anúncio até o fim e nenhum anúncio aparece ao abrir espaços por 1 hora. Assista a um segundo no mesmo dia e fique sem anúncios até a meia-noite.",
                      "Assista a um anúncio até o fim e nenhum anúncio aparece ao abrir espaços por 30 minutos."),
    "values-ru": ("Досмотрите рекламу до конца, и 1 час при открытии пространств рекламы не будет. Посмотрите вторую в тот же день, и рекламы не будет до полуночи.",
                  "Досмотрите рекламу до конца, и 30 минут при открытии пространств рекламы не будет."),
    "values-th": ("ดูโฆษณาให้จบ 1 ครั้ง แล้วจะไม่มีโฆษณาเมื่อเปิดพื้นที่เป็นเวลา 1 ชั่วโมง ดูครั้งที่สองในวันเดียวกันเพื่อใช้แบบไม่มีโฆษณาจนถึงเที่ยงคืน",
                  "ดูโฆษณาให้จบ 1 ครั้ง แล้วจะไม่มีโฆษณาเมื่อเปิดพื้นที่เป็นเวลา 30 นาที"),
    "values-tr": ("Bir reklamı sonuna kadar izle, 1 saat boyunca alanları açarken reklam çıkmaz. Aynı gün ikincisini izlersen gece yarısına kadar reklamsız kullanırsın.",
                  "Bir reklamı sonuna kadar izle, 30 dakika boyunca alanları açarken reklam çıkmaz."),
    "values-vi": ("Xem hết một quảng cáo và trong 1 giờ sẽ không có quảng cáo khi bạn mở không gian. Xem thêm lần thứ hai trong ngày để không có quảng cáo đến nửa đêm.",
                  "Xem hết một quảng cáo và trong 30 phút sẽ không có quảng cáo khi bạn mở không gian."),
    "values-zh-rTW": ("看完一則廣告後，1 小時內開啟空間都不會出現廣告。當天看第二次，就能免廣告到午夜 12 點。",
                      "看完一則廣告後，30 分鐘內開啟空間都不會出現廣告。"),
}

LISTING = {  # 자세한 설명의 '무료로 써요' 마지막 줄 (· 뒤)
    "ko": ("광고를 한 번 끝까지 보면 1시간, 그날 두 번째부터는 밤 12시까지 광고 없이 열 수 있어요.",
           "광고를 한 번 끝까지 보면 30분 동안 광고 없이 열 수 있어요."),
    "en": ("Watch one ad to the end to go ad-free for 1 hour, or until midnight from your second one that day.",
           "Watch an ad to the end to go ad-free for 30 minutes."),
    "de-DE": ("Sieh dir eine Werbung bis zum Ende an und bleib 1 Stunde werbefrei – ab der zweiten an einem Tag bis Mitternacht.",
              "Sieh dir eine Werbung bis zum Ende an und bleib 30 Minuten werbefrei."),
    "es-419": ("Mira un anuncio hasta el final y no tendrás anuncios durante 1 hora; desde el segundo del día, hasta la medianoche.",
               "Mira un anuncio hasta el final y no tendrás anuncios durante 30 minutos."),
    "fr-FR": ("Regardez une publicité jusqu'au bout pour être sans pub pendant 1 heure, ou jusqu'à minuit à partir de la deuxième de la journée.",
              "Regardez une publicité jusqu'au bout pour être sans pub pendant 30 minutes."),
    "id": ("Tonton satu iklan sampai selesai untuk bebas iklan selama 1 jam, atau sampai tengah malam mulai iklan kedua hari itu.",
           "Tonton satu iklan sampai selesai untuk bebas iklan selama 30 menit."),
    "it-IT": ("Guarda un annuncio fino alla fine per restare senza pubblicità per 1 ora, oppure fino a mezzanotte dal secondo della giornata.",
              "Guarda un annuncio fino alla fine per restare senza pubblicità per 30 minuti."),
    "ja-JP": ("広告を1本最後まで見ると1時間、その日2本目からは深夜0時まで広告なしで開けます。",
              "広告を1本最後まで見ると30分間、広告なしで開けます。"),
    "pt-BR": ("Assista a um anúncio até o fim para ficar sem anúncios por 1 hora, ou até a meia-noite a partir do segundo do dia.",
              "Assista a um anúncio até o fim para ficar sem anúncios por 30 minutos."),
    "ru-RU": ("Досмотрите рекламу до конца — и 1 час без рекламы, а со второй за день — до полуночи.",
              "Досмотрите рекламу до конца — и 30 минут без рекламы."),
    "th": ("ดูโฆษณาจนจบ 1 ครั้งเพื่อไม่มีโฆษณา 1 ชั่วโมง หรือถึงเที่ยงคืนตั้งแต่ครั้งที่สองของวัน",
           "ดูโฆษณาจนจบ 1 ครั้งเพื่อไม่มีโฆษณา 30 นาที"),
    "tr-TR": ("Bir reklamı sonuna kadar izle, 1 saat reklamsız kullan; günün ikincisinden itibaren gece yarısına kadar.",
              "Bir reklamı sonuna kadar izle, 30 dakika reklamsız kullan."),
    "vi": ("Xem hết một quảng cáo để không có quảng cáo trong 1 giờ, hoặc đến nửa đêm từ quảng cáo thứ hai trong ngày.",
           "Xem hết một quảng cáo để không có quảng cáo trong 30 phút."),
    "zh-TW": ("看完一則廣告可免廣告 1 小時，當天第二則起可免廣告到午夜 12 點。",
              "看完一則廣告可免廣告 30 分鐘。"),
}


def swap(text, old, new, where):
    assert text.count(old) >= 1, f"{where}: 못 찾음 {old!r}"
    return text.replace(old, new)


res = ROOT / "app/src/main/res"
for folder, (old, new) in FAQ.items():
    f = res / folder / "strings_screens.xml"
    s = f.read_text(encoding="utf-8")
    m = re.search(r'<string name="settings_faq_a13">.*?</string>', s)
    assert m, folder
    s = s[:m.start()] + swap(m.group(0), old, new, folder) + s[m.end():]
    f.write_text(s, encoding="utf-8")

# 안 쓰게 된 '자정까지' 문구
gone = 0
for f in res.glob("values*/strings_common.xml"):
    s = f.read_text(encoding="utf-8")
    t = re.sub(r'[ \t]*<string name="ad_reward_(title|granted)_midnight">.*?</string>\n', "", s)
    gone += (len(s) != len(t))
    f.write_text(t, encoding="utf-8")
assert gone == len(FAQ), gone

for f in sorted((ROOT / "store/i18n").glob("*.json")):
    d = json.loads(f.read_text(encoding="utf-8"))
    d["full"] = swap(d["full"], *LISTING[f.stem], f.stem)
    assert len(d["full"]) <= 4000
    f.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

p = ROOT / "store/listing.md"
s = p.read_text(encoding="utf-8")
s = swap(s, *LISTING["ko"], "listing ko")
s = swap(s, *LISTING["en"], "listing en")
s = swap(s, "끝까지 보면 1시간, 그날 두 번째부터 자정까지 공간 열기 광고(전면·앱 오프닝) 쉼(최대 24시간)",
         "끝까지 보면 볼 때마다 30분 공간 열기 광고(전면·앱 오프닝) 쉼(2026-12-12, 전에는 처음 1시간·두 번째부터 자정까지), 쉬는 중에 또 보면 그때부터 30분", "listing 규칙")
p.write_text(s, encoding="utf-8")
print("ok", len(FAQ), "faq,", gone, "files midnight removed,", len(LISTING), "listing")
