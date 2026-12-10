# C1·C4·C11 (2026-12-10): 만든 뒤 바로 열기 카드, 알림 권한 묻기·꺼짐 배너, 일부만 만들어졌을 때 안내. 14개 언어.
# strings_common.xml 끝(</resources> 앞)에 넣는다. 이미 있으면 건너뜀.
import sys
from pathlib import Path
RES = Path("app/src/main/res")
K = ["add_created_partial", "home_created_title", "home_created_open", "notif_ask_title", "notif_ask_message",
     "notif_ask_allow", "notif_ask_later", "home_notif_off_title", "home_notif_off_body", "home_notif_off_action"]
T = {
"values": ["Created %2$d of %1$d spaces. The rest couldn't be created: %3$s", "%1$s is ready", "Open now",
  "Get notifications?", "To show notifications from apps in your spaces, such as new messages, allow notifications.", "Allow", "Later",
  "Notifications are off", "Turn them on to get notifications from apps in your spaces.", "Turn on"],
"values-ko": ["%1$d개 중 %2$d개를 만들었어요. 나머지는 만들지 못했어요: %3$s", "%1$s 공간을 만들었어요", "지금 열기",
  "알림을 받을까요?", "공간 안 앱에 온 메시지 같은 알림을 보여 드리려면 알림을 허용해 주세요.", "허용", "나중에",
  "알림이 꺼져 있어요", "공간 안 앱의 알림을 받으려면 켜 주세요.", "켜기"],
"values-ja": ["%1$d個中%2$d個のスペースを作成しました。残りは作成できませんでした: %3$s", "%1$s を作成しました", "今すぐ開く",
  "通知を受け取りますか？", "スペース内のアプリに届いたメッセージなどの通知を表示するには、通知を許可してください。", "許可", "あとで",
  "通知がオフになっています", "スペース内のアプリの通知を受け取るにはオンにしてください。", "オンにする"],
"values-zh-rTW": ["已建立 %2$d 個空間 (共 %1$d 個)。其餘無法建立：%3$s", "已建立「%1$s」", "立即開啟",
  "要接收通知嗎？", "如要顯示空間內應用程式收到的訊息等通知，請允許通知。", "允許", "稍後",
  "通知已關閉", "開啟後即可接收空間內應用程式的通知。", "開啟"],
"values-es": ["Se crearon %2$d de %1$d espacios. El resto no se pudo crear: %3$s", "%1$s está listo", "Abrir ahora",
  "¿Quieres recibir notificaciones?", "Para mostrar notificaciones de las apps de tus espacios, como mensajes nuevos, permite las notificaciones.", "Permitir", "Más tarde",
  "Las notificaciones están desactivadas", "Actívalas para recibir notificaciones de las apps de tus espacios.", "Activar"],
"values-pt-rBR": ["%2$d de %1$d espaços foram criados. O restante não pôde ser criado: %3$s", "%1$s está pronto", "Abrir agora",
  "Receber notificações?", "Para mostrar notificações dos apps nos seus espaços, como novas mensagens, permita as notificações.", "Permitir", "Depois",
  "As notificações estão desativadas", "Ative para receber notificações dos apps nos seus espaços.", "Ativar"],
"values-de": ["%2$d von %1$d Bereichen erstellt. Der Rest konnte nicht erstellt werden: %3$s", "%1$s ist bereit", "Jetzt öffnen",
  "Benachrichtigungen erhalten?", "Erlaube Benachrichtigungen, damit Benachrichtigungen der Apps in deinen Bereichen, etwa neue Nachrichten, angezeigt werden.", "Erlauben", "Später",
  "Benachrichtigungen sind aus", "Schalte sie ein, um Benachrichtigungen der Apps in deinen Bereichen zu erhalten.", "Einschalten"],
"values-fr": ["%2$d espaces créés sur %1$d. Les autres n’ont pas pu être créés : %3$s", "%1$s est prêt", "Ouvrir",
  "Recevoir les notifications ?", "Pour afficher les notifications des applications de vos espaces, comme les nouveaux messages, autorisez les notifications.", "Autoriser", "Plus tard",
  "Les notifications sont désactivées", "Activez-les pour recevoir les notifications des applications de vos espaces.", "Activer"],
"values-it": ["Creati %2$d spazi su %1$d. Gli altri non sono stati creati: %3$s", "%1$s è pronto", "Apri ora",
  "Vuoi ricevere le notifiche?", "Per mostrare le notifiche delle app nei tuoi spazi, come i nuovi messaggi, consenti le notifiche.", "Consenti", "Più tardi",
  "Le notifiche sono disattivate", "Attivale per ricevere le notifiche delle app nei tuoi spazi.", "Attiva"],
"values-ru": ["Создано пространств: %2$d из %1$d. Остальные создать не удалось: %3$s", "%1$s готово", "Открыть",
  "Получать уведомления?", "Чтобы показывать уведомления приложений в ваших пространствах, например о новых сообщениях, разрешите уведомления.", "Разрешить", "Позже",
  "Уведомления выключены", "Включите их, чтобы получать уведомления приложений в ваших пространствах.", "Включить"],
"values-in": ["%2$d dari %1$d ruang berhasil dibuat. Sisanya tidak dapat dibuat: %3$s", "%1$s sudah siap", "Buka sekarang",
  "Terima notifikasi?", "Untuk menampilkan notifikasi dari aplikasi di ruang Anda, seperti pesan baru, izinkan notifikasi.", "Izinkan", "Nanti",
  "Notifikasi nonaktif", "Aktifkan untuk menerima notifikasi dari aplikasi di ruang Anda.", "Aktifkan"],
"values-vi": ["Đã tạo %2$d/%1$d không gian. Không thể tạo phần còn lại: %3$s", "%1$s đã sẵn sàng", "Mở ngay",
  "Nhận thông báo?", "Để hiện thông báo từ các ứng dụng trong không gian của bạn, như tin nhắn mới, hãy cho phép thông báo.", "Cho phép", "Để sau",
  "Thông báo đang tắt", "Hãy bật để nhận thông báo từ các ứng dụng trong không gian của bạn.", "Bật"],
"values-th": ["สร้างพื้นที่แล้ว %2$d จาก %1$d รายการ ส่วนที่เหลือสร้างไม่ได้: %3$s", "%1$s พร้อมแล้ว", "เปิดเลย",
  "รับการแจ้งเตือนไหม", "หากต้องการแสดงการแจ้งเตือนจากแอปในพื้นที่ของคุณ เช่น ข้อความใหม่ โปรดอนุญาตการแจ้งเตือน", "อนุญาต", "ไว้ทีหลัง",
  "การแจ้งเตือนปิดอยู่", "เปิดเพื่อรับการแจ้งเตือนจากแอปในพื้นที่ของคุณ", "เปิด"],
"values-tr": ["%1$d alandan %2$d tanesi oluşturuldu. Diğerleri oluşturulamadı: %3$s", "%1$s hazır", "Şimdi aç",
  "Bildirim almak ister misin?", "Alanlarındaki uygulamalardan gelen yeni mesaj gibi bildirimleri göstermek için bildirimlere izin ver.", "İzin ver", "Sonra",
  "Bildirimler kapalı", "Alanlarındaki uygulamaların bildirimlerini almak için aç.", "Aç"],
}
def esc(t): return t.replace("'", "\\'").replace('"', '\\"')
for d, vals in T.items():
    assert len(vals) == len(K), d
    p = RES / d / "strings_common.xml"; s = p.read_text()
    add = "".join(f'    <string name="{k}">{esc(v)}</string>\n' for k, v in zip(K, vals) if f'name="{k}"' not in s)
    i = s.rindex("</resources>"); s = s[:i] + add + s[i:]
    p.write_text(s)
print("ok", len(T))
