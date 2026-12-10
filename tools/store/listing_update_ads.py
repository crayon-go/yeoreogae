# 2026-12-10: 스토어 설명의 광고 문구(간격·보상 1시간/자정)와 '푸시 알림 제한' 문장 고치기. 15개 언어.
# listing.md(ko, en) + store/i18n/*.json 의 full. 실제 Play 반영은 다음 출시 때 Console 에서.
import json, glob, sys
from pathlib import Path
N = {  # F2, F4, K2
"ko": ("· 공간을 열 때 가끔 광고가 나오고, 닫으면 바로 열려요. 처음 하루와 새 알림이 온 공간, 방금 연 공간은 광고 없이 열려요.",
       "· 광고를 한 번 끝까지 보면 1시간, 그날 두 번째부터는 밤 12시까지 광고 없이 열 수 있어요.",
       "· 일부 앱은 공간에서 완벽하게 작동하지 않을 수 있어요. 다른 앱을 거치는 로그인, 파일 공유 등 일부 기능이 제한될 수 있어요."),
"en": ("· An ad sometimes appears when you open a space; close it and the space opens right away. No ads on your first day, for spaces with new notifications, or for a space you just opened.",
       "· Watch one ad to the end to go ad-free for 1 hour, or until midnight from your second one that day.",
       "· Some apps may not work perfectly in a space. Some features, such as sign-in through another app and file sharing, may be limited."),
"de-DE": ("· Beim Öffnen eines Bereichs erscheint manchmal Werbung; schließe sie, und der Bereich öffnet sich sofort. Keine Werbung am ersten Tag, bei Bereichen mit neuen Benachrichtigungen oder bei einem gerade geöffneten Bereich.",
          "· Sieh dir eine Werbung bis zum Ende an und bleib 1 Stunde werbefrei – ab der zweiten an einem Tag bis Mitternacht.",
          "· Manche Apps funktionieren in einem Bereich eventuell nicht einwandfrei. Einige Funktionen, etwa die Anmeldung über eine andere App und das Teilen von Dateien, können eingeschränkt sein."),
"es-419": ("· A veces aparece un anuncio al abrir un espacio; ciérralo y el espacio se abre de inmediato. Sin anuncios el primer día, en espacios con notificaciones nuevas ni en un espacio que acabas de abrir.",
           "· Mira un anuncio hasta el final y no tendrás anuncios durante 1 hora; desde el segundo del día, hasta la medianoche.",
           "· Es posible que algunas apps no funcionen perfectamente en un espacio. Algunas funciones, como el inicio de sesión a través de otra app y compartir archivos, pueden estar limitadas."),
"fr-FR": ("· Une publicité s'affiche parfois à l'ouverture d'un espace ; fermez-la et l'espace s'ouvre aussitôt. Pas de publicité le premier jour, pour un espace avec de nouvelles notifications ni pour un espace que vous venez d'ouvrir.",
          "· Regardez une publicité jusqu'au bout pour être sans pub pendant 1 heure, ou jusqu'à minuit à partir de la deuxième de la journée.",
          "· Certaines applications peuvent ne pas fonctionner parfaitement dans un espace. Certaines fonctions, comme la connexion via une autre application et le partage de fichiers, peuvent être limitées."),
"id": ("· Kadang iklan muncul saat Anda membuka ruang; tutup iklan dan ruang langsung terbuka. Tanpa iklan di hari pertama, untuk ruang dengan notifikasi baru, atau ruang yang baru saja Anda buka.",
       "· Tonton satu iklan sampai selesai untuk bebas iklan selama 1 jam, atau sampai tengah malam mulai iklan kedua hari itu.",
       "· Beberapa aplikasi mungkin tidak berfungsi sempurna di ruang. Beberapa fitur, seperti login melalui aplikasi lain dan berbagi file, mungkin dibatasi."),
"it-IT": ("· A volte, quando apri uno spazio, compare un annuncio; chiudilo e lo spazio si apre subito. Nessun annuncio il primo giorno, per gli spazi con nuove notifiche o per uno spazio appena aperto.",
          "· Guarda un annuncio fino alla fine per restare senza pubblicità per 1 ora, oppure fino a mezzanotte dal secondo della giornata.",
          "· Alcune app potrebbero non funzionare perfettamente in uno spazio. Alcune funzioni, come l'accesso tramite un'altra app e la condivisione di file, potrebbero essere limitate."),
"ja-JP": ("· スペースを開くときにときどき広告が表示され、閉じるとすぐにスペースが開きます。使い始めの1日、新しい通知があるスペース、開いたばかりのスペースは広告なしで開きます。",
          "· 広告を1本最後まで見ると1時間、その日2本目からは深夜0時まで広告なしで開けます。",
          "· 一部のアプリは、スペースでは完全に動作しないことがあります。別のアプリを経由するログイン、ファイル共有などの一部機能が制限される場合があります。"),
"pt-BR": ("· Às vezes aparece um anúncio quando você abre um espaço; feche e o espaço abre na hora. Sem anúncios no primeiro dia, em espaços com notificações novas ou em um espaço que você acabou de abrir.",
          "· Assista a um anúncio até o fim para ficar sem anúncios por 1 hora, ou até a meia-noite a partir do segundo do dia.",
          "· Alguns apps podem não funcionar perfeitamente em um espaço. Alguns recursos, como login por outro app e compartilhamento de arquivos, podem ser limitados."),
"ru-RU": ("· Иногда при открытии пространства показывается реклама; закройте её, и пространство сразу откроется. Без рекламы в первый день, для пространств с новыми уведомлениями и для только что открытого пространства.",
          "· Досмотрите рекламу до конца — и 1 час без рекламы, а со второй за день — до полуночи.",
          "· Некоторые приложения могут работать в пространстве не идеально. Некоторые функции, например вход через другое приложение и обмен файлами, могут быть ограничены."),
"th": ("· บางครั้งจะมีโฆษณาเมื่อคุณเปิดพื้นที่ ปิดแล้วพื้นที่จะเปิดทันที ไม่มีโฆษณาในวันแรก สำหรับพื้นที่ที่มีการแจ้งเตือนใหม่ หรือพื้นที่ที่เพิ่งเปิด",
       "· ดูโฆษณาจนจบ 1 ครั้งเพื่อไม่มีโฆษณา 1 ชั่วโมง หรือถึงเที่ยงคืนตั้งแต่ครั้งที่สองของวัน",
       "· บางแอปอาจทำงานในพื้นที่ได้ไม่สมบูรณ์ ฟีเจอร์บางอย่าง เช่น การเข้าสู่ระบบผ่านแอปอื่นและการแชร์ไฟล์ อาจถูกจำกัด"),
"tr-TR": ("· Bir alanı açtığında bazen reklam çıkar; kapattığında alan hemen açılır. İlk gün, yeni bildirimi olan alanlarda ve az önce açtığın alanda reklam çıkmaz.",
          "· Bir reklamı sonuna kadar izle, 1 saat reklamsız kullan; günün ikincisinden itibaren gece yarısına kadar.",
          "· Bazı uygulamalar bir alanda tam olarak çalışmayabilir. Başka bir uygulama üzerinden oturum açma ve dosya paylaşma gibi bazı özellikler sınırlı olabilir."),
"vi": ("· Thỉnh thoảng sẽ có quảng cáo khi bạn mở không gian; đóng lại là không gian mở ngay. Không có quảng cáo trong ngày đầu tiên, với không gian có thông báo mới hoặc không gian vừa mở.",
       "· Xem hết một quảng cáo để không có quảng cáo trong 1 giờ, hoặc đến nửa đêm từ quảng cáo thứ hai trong ngày.",
       "· Một số ứng dụng có thể không hoạt động hoàn hảo trong không gian. Một số tính năng như đăng nhập qua ứng dụng khác và chia sẻ tệp có thể bị hạn chế."),
"zh-TW": ("· 開啟空間時偶爾會顯示廣告，關閉後空間就會立即開啟。使用的第一天、有新通知的空間和剛開過的空間不會顯示廣告。",
          "· 看完一則廣告可免廣告 1 小時，當天第二則起可免廣告到午夜 12 點。",
          "· 部分應用程式在空間中可能無法完全正常運作。透過其他應用程式登入和檔案分享等部分功能可能受到限制。"),
}
def fix(full, new):
    lines = full.split("\n")
    secs = [i for i, l in enumerate(lines) if l.startswith("■")]
    assert len(secs) == 4
    lines[secs[1] + 2] = new[0]; lines[secs[1] + 4] = new[1]; lines[secs[3] + 2] = new[2]
    return "\n".join(lines)
for f in sorted(glob.glob("store/i18n/*.json")):
    code = Path(f).stem
    d = json.load(open(f, encoding="utf-8"))
    d["full"] = fix(d["full"], N[code]); assert len(d["full"]) <= 4000
    Path(f).write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
# listing.md: ```text 블록 안의 ko / en 전체 설명
p = Path("store/listing.md"); s = p.read_text()
blocks = s.split("```")
done = 0
for i in range(1, len(blocks), 2):
    b = blocks[i]
    if b.count("\n■") == 4 or b.count("■") == 4:
        body = b[len("text\n"):] if b.startswith("text\n") else b
        lang = "ko" if "공간" in body else "en"
        blocks[i] = (b[:len(b) - len(body)]) + fix(body.rstrip("\n"), N[lang]) + "\n"
        done += 1
p.write_text("```".join(blocks)); print("listing blocks", done)
