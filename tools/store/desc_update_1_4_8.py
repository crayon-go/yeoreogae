"""자세한 설명 '주요 기능' 갱신 (2026-12-15 전수 점검, 1.4.8 과 함께 올림).
- 3번째 줄 '계정과 데이터가 섞이지 않아요'(장담) → '로그인과 앱 데이터는 공간마다 따로 보관'
- 7번째 줄 '링크 열기' → 링크·사진·파일 공유 + 사이트마다 같은 공간
- 잠금 다음에 6줄 추가: 한 공간에 여러 앱, 알림 시간, 알림 잘 받기, 실행 중인 공간, 위젯·빠른 설정, 설정 백업
사용: python3 -I tools/store/desc_update_1_4_8.py  (ko·en 은 store/listing.md, 나머지는 store/i18n/<코드>.json 의 full)
여러 번 돌려도 같은 결과 (이미 바뀐 언어는 건너뜀)."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

T = {
    "ko": ("· 독립된 로그인 — 새 공간은 빈 상태로 시작하고, 로그인과 앱 데이터는 공간마다 따로 보관돼요.",
           "· 링크·사진 공유 — 공유받은 링크와 사진·파일을 원하는 공간에서 열고, 사이트마다 늘 같은 공간에서 열리게 할 수 있어요.",
           ["· 한 공간에 여러 앱 — 같은 회사 앱끼리 한 공간에 넣어 로그인을 함께 써요.",
            "· 알림 시간 — 공간마다 정한 시간에만 알림을 받아요.",
            "· 알림 잘 받기 — 알림이 늦거나 안 오면 무엇을 고칠지 설정에서 바로 보여 줘요.",
            "· 실행 중인 공간 — 홈에서 실행 중인 공간을 보고 한 번에 모두 종료해요.",
            "· 위젯·빠른 설정 — 최근에 연 공간을 홈 화면 위젯과 빠른 설정 타일에서 바로 열어요.",
            "· 설정 백업 — 공간 이름·색·아이콘·잠금·링크 규칙을 파일로 저장해 새 폰에서 되살려요."]),
    "en": ("· Separate sign-ins — a new space starts empty, and each space keeps its own sign-ins and app data.",
           "· Share links and photos — open shared links, photos and files in the space you choose, and always open certain sites in the same space.",
           ["· Several apps in one space — put apps from the same company in one space to share their sign-in.",
            "· Notification hours — get a space's notifications only during the hours you set.",
            "· Reliable notifications — if notifications arrive late or not at all, Settings shows what to fix.",
            "· Running spaces — see which spaces are running on the home screen and stop them all at once.",
            "· Widget and Quick Settings — open recently used spaces from a home screen widget or a Quick Settings tile.",
            "· Settings backup — save space names, colors, icons, locks and link rules to a file and restore them on a new phone."]),
    "ja-JP": ("· ログインは別々 — 新しいスペースは空の状態から始まり、ログインとアプリのデータはスペースごとに保管されます。",
              "· リンク・写真の共有 — 共有されたリンクや写真・ファイルを好きなスペースで開けます。サイトごとにいつも同じスペースで開くこともできます。",
              ["· 1つのスペースに複数のアプリ — 同じ会社のアプリを同じスペースに入れて、ログインを共有できます。",
               "· 通知の時間 — スペースごとに、決めた時間だけ通知を受け取れます。",
               "· 通知をきちんと受け取る — 通知が遅れる・届かないときは、何を直せばよいかを設定で表示します。",
               "· 実行中のスペース — ホームで実行中のスペースを確認し、まとめて終了できます。",
               "· ウィジェット・クイック設定 — 最近開いたスペースをホーム画面のウィジェットやクイック設定タイルからすぐ開けます。",
               "· 設定のバックアップ — スペースの名前・色・アイコン・ロック・リンクのルールをファイルに保存し、新しいスマホで復元できます。"]),
    "zh-TW": ("· 登入各自獨立 — 新空間從空白開始，登入資訊與應用程式資料會分別保存在各個空間。",
              "· 分享連結和相片 — 收到的連結、相片和檔案都能在想要的空間開啟，也能讓特定網站一律在同一個空間開啟。",
              ["· 一個空間多個應用程式 — 把同一家公司的應用程式放進同一個空間，共用登入。",
               "· 通知時段 — 每個空間只在設定的時段接收通知。",
               "· 確實收到通知 — 通知延遲或收不到時，設定會告訴你該調整哪裡。",
               "· 執行中的空間 — 在主畫面查看執行中的空間，並一次全部停止。",
               "· 小工具與快速設定 — 從主畫面小工具或快速設定圖塊直接開啟最近使用的空間。",
               "· 設定備份 — 將空間名稱、顏色、圖示、鎖定和連結規則存成檔案，在新手機上還原。"]),
    "de-DE": ("· Getrennte Anmeldungen – ein neuer Bereich startet leer, und jeder Bereich speichert eigene Anmeldungen und App-Daten.",
              "· Links und Fotos teilen – öffne geteilte Links, Fotos und Dateien im Bereich deiner Wahl und bestimmte Websites immer im selben Bereich.",
              ["· Mehrere Apps in einem Bereich – lege Apps desselben Anbieters in einen Bereich, damit sie die Anmeldung teilen.",
               "· Benachrichtigungszeiten – erhalte Benachrichtigungen eines Bereichs nur zu festgelegten Zeiten.",
               "· Zuverlässige Benachrichtigungen – kommen Benachrichtigungen spät oder gar nicht, zeigen die Einstellungen, was zu tun ist.",
               "· Aktive Bereiche – sieh auf der Startseite, welche Bereiche laufen, und beende alle auf einmal.",
               "· Widget und Schnelleinstellungen – öffne zuletzt genutzte Bereiche über ein Startbildschirm-Widget oder eine Kachel.",
               "· Einstellungen sichern – speichere Namen, Farben, Symbole, Sperren und Link-Regeln in einer Datei und stelle sie auf einem neuen Handy wieder her."]),
    "es-419": ("· Inicios de sesión separados — un espacio nuevo empieza vacío y cada espacio guarda sus propios inicios de sesión y datos de apps.",
               "· Comparte enlaces y fotos — abre enlaces, fotos y archivos compartidos en el espacio que elijas, y abre siempre ciertos sitios en el mismo espacio.",
               ["· Varias apps en un espacio — pon apps de la misma empresa en un espacio para compartir el inicio de sesión.",
                "· Horario de notificaciones — recibe las notificaciones de un espacio solo en el horario que elijas.",
                "· Notificaciones sin fallos — si llegan tarde o no llegan, Configuración te muestra qué corregir.",
                "· Espacios en ejecución — mira en el inicio qué espacios están abiertos y detenlos todos a la vez.",
                "· Widget y Configuración rápida — abre los espacios recientes desde un widget o un mosaico de Configuración rápida.",
                "· Copia de la configuración — guarda nombres, colores, íconos, bloqueos y reglas de enlaces en un archivo y restáuralos en un teléfono nuevo."]),
    "pt-BR": ("· Logins separados — um espaço novo começa vazio, e cada espaço guarda seus próprios logins e dados de apps.",
              "· Compartilhe links e fotos — abra links, fotos e arquivos compartilhados no espaço que quiser e sempre abra certos sites no mesmo espaço.",
              ["· Vários apps em um espaço — coloque apps da mesma empresa em um espaço para compartilhar o login.",
               "· Horário de notificações — receba as notificações de um espaço só no horário que você definir.",
               "· Notificações sem falhas — se elas atrasam ou não chegam, as Configurações mostram o que corrigir.",
               "· Espaços em execução — veja na tela inicial quais espaços estão abertos e pare todos de uma vez.",
               "· Widget e Configurações rápidas — abra os espaços recentes por um widget ou um bloco das Configurações rápidas.",
               "· Backup das configurações — salve nomes, cores, ícones, bloqueios e regras de links em um arquivo e restaure em um celular novo."]),
    "fr-FR": ("· Connexions séparées — un nouvel espace démarre vide, et chaque espace garde ses propres connexions et données d'applis.",
              "· Partage de liens et de photos — ouvrez les liens, photos et fichiers partagés dans l'espace de votre choix, et certains sites toujours dans le même espace.",
              ["· Plusieurs applis dans un espace — regroupez les applis d'un même éditeur dans un espace pour partager la connexion.",
               "· Horaires de notification — recevez les notifications d'un espace seulement aux heures choisies.",
               "· Notifications sans faute — si elles arrivent en retard ou pas du tout, les Paramètres indiquent quoi corriger.",
               "· Espaces en cours — voyez sur l'accueil les espaces en cours et arrêtez-les tous d'un coup.",
               "· Widget et Réglages rapides — ouvrez les espaces récents depuis un widget ou une vignette des Réglages rapides.",
               "· Sauvegarde des réglages — enregistrez noms, couleurs, icônes, verrous et règles de liens dans un fichier et restaurez-les sur un nouveau téléphone."]),
    "it-IT": ("· Accessi separati — un nuovo spazio parte vuoto e ogni spazio conserva i propri accessi e dati delle app.",
              "· Condividi link e foto — apri link, foto e file condivisi nello spazio che scegli e apri sempre certi siti nello stesso spazio.",
              ["· Più app in uno spazio — metti le app della stessa azienda in uno spazio per condividere l'accesso.",
               "· Orari delle notifiche — ricevi le notifiche di uno spazio solo negli orari che imposti.",
               "· Notifiche senza problemi — se arrivano in ritardo o non arrivano, le Impostazioni mostrano cosa sistemare.",
               "· Spazi in esecuzione — vedi nella schermata principale quali spazi sono attivi e fermali tutti insieme.",
               "· Widget e Impostazioni rapide — apri gli spazi recenti da un widget o da un riquadro delle Impostazioni rapide.",
               "· Backup delle impostazioni — salva nomi, colori, icone, blocchi e regole dei link in un file e ripristinali su un nuovo telefono."]),
    "ru-RU": ("· Раздельные входы — новое пространство начинается с нуля, и каждое хранит свои входы и данные приложений.",
              "· Ссылки и фото — открывайте полученные ссылки, фото и файлы в нужном пространстве, а некоторые сайты — всегда в одном и том же.",
              ["· Несколько приложений в одном пространстве — поместите приложения одной компании в одно пространство, чтобы у них был общий вход.",
               "· Время уведомлений — получайте уведомления пространства только в выбранные часы.",
               "· Надёжные уведомления — если уведомления опаздывают или не приходят, в настройках видно, что исправить.",
               "· Запущенные пространства — на главном экране видно, какие пространства запущены, и их можно остановить все сразу.",
               "· Виджет и быстрые настройки — открывайте недавние пространства из виджета на главном экране или плитки быстрых настроек.",
               "· Резервная копия настроек — сохраните названия, цвета, значки, блокировки и правила ссылок в файл и восстановите их на новом телефоне."]),
    "id": ("· Login terpisah — ruang baru dimulai kosong, dan setiap ruang menyimpan login serta data aplikasinya sendiri.",
           "· Bagikan link dan foto — buka link, foto, dan file yang dibagikan di ruang pilihan Anda, dan buka situs tertentu selalu di ruang yang sama.",
           ["· Beberapa aplikasi dalam satu ruang — taruh aplikasi dari perusahaan yang sama dalam satu ruang untuk berbagi login.",
            "· Jam notifikasi — terima notifikasi ruang hanya pada jam yang Anda tentukan.",
            "· Notifikasi lancar — jika notifikasi terlambat atau tidak datang, Setelan menunjukkan apa yang perlu diperbaiki.",
            "· Ruang yang berjalan — lihat di beranda ruang mana yang berjalan dan hentikan semuanya sekaligus.",
            "· Widget dan Setelan Cepat — buka ruang terbaru dari widget layar utama atau ubin Setelan Cepat.",
            "· Cadangan setelan — simpan nama, warna, ikon, kunci, dan aturan link ruang ke file, lalu pulihkan di ponsel baru."]),
    "vi": ("· Đăng nhập riêng — không gian mới bắt đầu trống, và mỗi không gian giữ đăng nhập cùng dữ liệu ứng dụng riêng.",
           "· Chia sẻ đường liên kết và ảnh — mở đường liên kết, ảnh và tệp được chia sẻ trong không gian bạn chọn, và luôn mở một số trang web trong cùng một không gian.",
           ["· Nhiều ứng dụng trong một không gian — đặt các ứng dụng cùng công ty vào một không gian để dùng chung đăng nhập.",
            "· Giờ nhận thông báo — chỉ nhận thông báo của một không gian trong khung giờ bạn đặt.",
            "· Nhận thông báo ổn định — nếu thông báo đến muộn hoặc không đến, Cài đặt sẽ cho biết cần sửa gì.",
            "· Không gian đang chạy — xem trên màn hình chính không gian nào đang chạy và dừng tất cả cùng lúc.",
            "· Tiện ích và Cài đặt nhanh — mở các không gian gần đây từ tiện ích màn hình chính hoặc ô Cài đặt nhanh.",
            "· Sao lưu cài đặt — lưu tên, màu, biểu tượng, khóa và quy tắc liên kết của không gian vào tệp và khôi phục trên điện thoại mới."]),
    "th": ("· แยกการเข้าสู่ระบบ — พื้นที่ใหม่เริ่มต้นแบบว่างเปล่า และแต่ละพื้นที่เก็บการเข้าสู่ระบบและข้อมูลแอปของตัวเอง",
           "· แชร์ลิงก์และรูปภาพ — เปิดลิงก์ รูปภาพ และไฟล์ที่ได้รับในพื้นที่ที่ต้องการ และให้บางเว็บไซต์เปิดในพื้นที่เดิมเสมอ",
           ["· หลายแอปในพื้นที่เดียว — ใส่แอปของบริษัทเดียวกันไว้ในพื้นที่เดียวเพื่อใช้การเข้าสู่ระบบร่วมกัน",
            "· เวลารับการแจ้งเตือน — รับการแจ้งเตือนของพื้นที่เฉพาะช่วงเวลาที่ตั้งไว้",
            "· รับการแจ้งเตือนให้ครบ — หากการแจ้งเตือนมาช้าหรือไม่มา การตั้งค่าจะบอกว่าต้องแก้อะไร",
            "· พื้นที่ที่กำลังทำงาน — ดูในหน้าหลักว่าพื้นที่ใดกำลังทำงาน และหยุดทั้งหมดได้ในครั้งเดียว",
            "· วิดเจ็ตและการตั้งค่าด่วน — เปิดพื้นที่ล่าสุดจากวิดเจ็ตบนหน้าจอหลักหรือไทล์การตั้งค่าด่วน",
            "· สำรองการตั้งค่า — บันทึกชื่อ สี ไอคอน การล็อก และกฎลิงก์ของพื้นที่เป็นไฟล์ แล้วกู้คืนบนโทรศัพท์เครื่องใหม่"]),
    "tr-TR": ("· Ayrı oturumlar — yeni bir alan boş başlar ve her alan kendi oturumlarını ve uygulama verilerini saklar.",
              "· Bağlantı ve fotoğraf paylaşımı — paylaşılan bağlantıları, fotoğrafları ve dosyaları istediğiniz alanda açın; bazı siteleri her zaman aynı alanda açın.",
              ["· Bir alanda birden fazla uygulama — aynı şirketin uygulamalarını bir alana koyarak oturumu paylaştırın.",
               "· Bildirim saatleri — bir alanın bildirimlerini yalnızca belirlediğiniz saatlerde alın.",
               "· Sorunsuz bildirimler — bildirimler geç gelir ya da hiç gelmezse, Ayarlar neyi düzeltmeniz gerektiğini gösterir.",
               "· Çalışan alanlar — ana ekranda hangi alanların çalıştığını görün ve hepsini tek seferde durdurun.",
               "· Widget ve Hızlı Ayarlar — son açılan alanları ana ekran widget'ından veya Hızlı Ayarlar kutucuğundan açın.",
               "· Ayar yedeği — alan adlarını, renkleri, simgeleri, kilitleri ve bağlantı kurallarını bir dosyaya kaydedip yeni telefonda geri yükleyin."]),
}


def patch(full: str, code: str) -> str:
    sep, links, new = T[code]
    if new[0] in full:
        return full
    lines = full.split("\n")
    head = [i for i, l in enumerate(lines) if l.startswith("■")][0]
    bullets = []
    j = head + 1
    while j < len(lines) and lines[j].startswith("·"):
        bullets.append(j)
        j += 1
    assert len(bullets) == 9, (code, len(bullets))
    lines[bullets[2]] = sep
    lines[bullets[6]] = links
    lines[bullets[8]:bullets[8]] = new  # 잠금(8번째) 다음, '다크 모드…' 앞
    out = "\n".join(lines)
    assert len(out) <= 4000, (code, len(out))
    return out


def main():
    # ko·en: listing.md 의 ```text 블록 (■ 4개)
    p = ROOT / "store/listing.md"
    s = p.read_text(encoding="utf-8")
    blocks = s.split("```")
    for i in range(1, len(blocks), 2):
        b = blocks[i]
        if b.count("■") == 4:
            body = b[len("text\n"):]
            code = "ko" if "공간" in body else "en"
            new = patch(body.rstrip("\n"), code)
            blocks[i] = "text\n" + new + "\n"
            print(code, len(new))
            if code == "en":
                nxt = len(new)
    s = "```".join(blocks)
    s = re.sub(r"### Full description \(\d+/4000\)", f"### Full description ({nxt}/4000)", s)
    p.write_text(s, encoding="utf-8")
    for code in [c for c in T if c not in ("ko", "en")]:
        f = ROOT / f"store/i18n/{code}.json"
        d = json.loads(f.read_text(encoding="utf-8"))
        d["full"] = patch(d["full"], code)
        f.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(code, len(d["full"]))


if __name__ == "__main__":
    main()
