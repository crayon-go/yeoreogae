# A8/A10 (2026-12-10): FAQ 최신화 + 공간 분리 한계 고지 + 환영 문구 정확하게. 14개 언어.
import re, sys
from pathlib import Path
RES = Path(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res")
K = ["a4", "a6", "a8", "a12", "a13", "q15", "a15", "welcome"]
T = {
"values-ko": [
"공간 옆 ⋯ → '잠금 켜기'를 누르면, 그 공간을 열거나 지우거나 처음 상태로 되돌릴 때 지문이나 휴대폰 화면 잠금으로 확인해요. 쓰다가 화면을 끄거나 30초 넘게 다른 곳에 있다 돌아오면 다시 잠기고, 잠금 화면의 알림에는 내용 대신 '새 알림이 있어요'만 보여요. 휴대폰에 화면 잠금이 설정돼 있어야 하고 Android 10 이상에서 쓸 수 있어요.",
"카카오 계정 로그인은 공간에서도 돼요. 구글 로그인처럼 다른 앱을 거치는 일부 로그인은 공간에서 실패할 수 있으니, 그럴 땐 전화번호나 이메일로 로그인해 보세요.",
"공간 옆 ⋯ 에서 알림이 켜져 있는지 확인해 주세요. 메신저처럼 푸시 알림을 쓰는 앱은 대부분 공간에서도 알림이 와요. 잘 안 오면 휴대폰 설정 → 앱 → %1$s → 배터리를 '제한 없음'으로 바꿔 보세요. 일부 앱은 공간에서 알림이 오지 않을 수 있어요.",
"공간을 열 때 가끔 전면 광고가 나오고, 광고를 닫으면 공간이 열려요. 처음 쓰는 하루(또는 처음 5번), 새 알림이 온 공간을 열 때, 같은 공간을 5분 안에 다시 열 때는 광고가 나오지 않아요. 광고 사이는 3분 넘게 띄우고 하루 15번까지만 보여요. 몇몇 화면 아래에는 작은 배너 광고가 있어요.",
"광고를 한 번 끝까지 보면 1시간 동안 공간을 열 때 광고가 나오지 않아요. 그날 두 번째로 보면 밤 12시까지 광고 없이 쓸 수 있어요. 공간이 2개 이상이면 홈 아래에, 설정에도 있어요. 화면 아래 배너는 그대로 보여요.",
"공간끼리 완전히 분리돼요?",
"로그인 정보와 앱 데이터는 공간마다 따로 보관돼요. 다만 휴대폰 입장에서는 모든 공간이 '%1$s' 앱 하나라서, 사진·다운로드 같은 공용 저장공간과 클립보드, 기기 정보는 공간끼리, 그리고 원본 앱과 함께 써요. 다른 사람과 휴대폰을 나눠 쓰듯 완전히 분리해야 한다면 휴대폰 설정의 '사용자 추가'를 써 주세요.",
"회원가입·통계 없이 써요. 공간 안의 대화·사진·로그인 정보는 운영자가 수집하지 않아요.",
],
"values": [
"Tap ⋯ next to a space → 'Turn on lock', and you'll confirm with your fingerprint or screen lock whenever you open, delete or reset that space. It locks again if you turn off the screen or leave for more than 30 seconds, and lock-screen notifications show only 'New notification' instead of their content. Your phone needs a screen lock, and Android 10 or later is required.",
"Signing in with a Kakao account works in spaces. Some sign-ins that go through another app, such as Google sign-in, may fail in a space. If that happens, try signing in with your phone number or email.",
"Check that notifications are on in the ⋯ menu next to the space. Most apps that use push notifications, such as messengers, also notify you from a space. If they don't arrive reliably, go to phone Settings → Apps → %1$s → Battery and choose 'Unrestricted'. Some apps may not send notifications from a space.",
"A full-screen ad sometimes appears when you open a space, and the space opens when you close it. No ad appears during your first day (or first 5 opens), when the space has new notifications, or when you reopen the same space within 5 minutes. Ads are at least 3 minutes apart and shown at most 15 times a day. Some screens have a small banner ad at the bottom.",
"Watch an ad to the end and no ads appear when you open spaces for 1 hour. Watch a second one that day and you're ad-free until midnight. You'll find it below your spaces on the home screen (with 2 or more spaces) and in settings. Banner ads at the bottom of the screen still appear.",
"Are spaces completely separate?",
"Sign-in info and app data are kept separately for each space. To your phone, though, every space is part of the single %1$s app, so shared storage such as photos and downloads, the clipboard, and device info are shared between spaces and with the original app. If you need full separation, like sharing a phone with someone else, use 'Add user' in your phone's settings.",
"No sign-up or analytics. We never collect the chats, photos or sign-in info in your spaces.",
],
"values-ja": [
"スペースの横の ⋯ →「ロックをオン」をタップすると、そのスペースを開く・削除する・初期状態に戻すときに指紋または画面ロックで確認します。使用中に画面をオフにしたり、30秒以上ほかの画面に移ったりすると再びロックされ、ロック画面の通知には内容の代わりに「新しい通知があります」だけが表示されます。端末に画面ロックが設定されていること、Android 10 以降であることが必要です。",
"カカオアカウントでのログインはスペースでも使えます。Google ログインなど、別のアプリを経由する一部のログインはスペースで失敗することがあります。その場合は電話番号またはメールアドレスでログインしてみてください。",
"スペースの横の ⋯ で通知がオンになっているか確認してください。メッセンジャーなどプッシュ通知を使うアプリの多くは、スペースでも通知が届きます。届きにくい場合は、端末の設定 → アプリ → %1$s → バッテリーを「制限なし」にしてください。一部のアプリはスペースで通知が届かないことがあります。",
"スペースを開くときにときどき全画面広告が表示され、閉じるとスペースが開きます。使い始めの1日間（または最初の5回）、新しい通知があるスペースを開くとき、同じスペースを5分以内に開き直すときは広告が出ません。広告の間隔は3分以上あけ、1日15回までです。一部の画面の下部には小さなバナー広告があります。",
"広告を最後まで見ると、1時間スペースを開くときに広告が表示されません。その日2回目に見ると、深夜0時まで広告なしで使えます。スペースが2つ以上あるとホームの下部に、設定にもあります。画面下部のバナー広告は引き続き表示されます。",
"スペース同士は完全に分かれていますか？",
"ログイン情報とアプリのデータはスペースごとに別々に保存されます。ただし端末から見るとすべてのスペースが「%1$s」アプリ1つなので、写真・ダウンロードなどの共有ストレージ、クリップボード、端末情報はスペース同士、そして元のアプリと共有されます。ほかの人と端末を分けて使うように完全に分けたい場合は、端末の設定の「ユーザーを追加」を使ってください。",
"会員登録・分析なし。スペース内のトーク・写真・ログイン情報を運営者が収集することはありません。",
],
"values-zh-rTW": [
"輕觸空間旁的 ⋯ →「開啟鎖定」，之後開啟、刪除或重設該空間時，都需要用指紋或螢幕鎖定驗證。使用中關閉螢幕或離開超過 30 秒就會再次鎖定，鎖定畫面上的通知也只會顯示「有新通知」而不顯示內容。手機必須設定螢幕鎖定，且需要 Android 10 以上版本。",
"在空間中也能用 Kakao 帳號登入。部分需透過其他應用程式的登入方式 (例如 Google 登入) 可能會在空間中失敗，這時請改用電話號碼或電子郵件登入。",
"請在空間旁的 ⋯ 確認通知已開啟。大多數使用推播通知的應用程式 (例如通訊軟體) 在空間中也會收到通知。若通知不穩定，請到手機設定 → 應用程式 → %1$s → 電池，改為「不受限制」。部分應用程式在空間中可能收不到通知。",
"開啟空間時偶爾會出現全螢幕廣告，關閉廣告後空間就會開啟。使用的第一天 (或前 5 次)、開啟有新通知的空間，或 5 分鐘內再次開啟同一個空間時，都不會出現廣告。廣告之間至少間隔 3 分鐘，每天最多 15 次。部分畫面底部有小型橫幅廣告。",
"看完一則廣告後，1 小時內開啟空間都不會出現廣告。當天看第二次，就能免廣告到午夜 12 點。空間有 2 個以上時可在主畫面下方找到，設定中也有。畫面底部的橫幅廣告仍會顯示。",
"空間之間是完全分開的嗎？",
"登入資訊和應用程式資料會依空間分開保存。不過對手機來說，所有空間都屬於同一個「%1$s」應用程式，因此相片、下載等共用儲存空間、剪貼簿和裝置資訊，會在空間之間以及與原本的應用程式共用。如果需要像與他人共用手機那樣完全分開，請使用手機設定中的「新增使用者」。",
"免註冊、無數據分析。我們不會收集空間內的聊天、相片或登入資訊。",
],
"values-es": [
"Toca ⋯ junto a un espacio → 'Activar bloqueo' y tendrás que confirmar con tu huella digital o bloqueo de pantalla cada vez que lo abras, lo elimines o lo restablezcas. Se vuelve a bloquear si apagas la pantalla o sales durante más de 30 segundos, y en la pantalla de bloqueo sus notificaciones solo muestran 'Tienes una notificación nueva' en lugar del contenido. Tu teléfono necesita un bloqueo de pantalla y se requiere Android 10 o una versión posterior.",
"Iniciar sesión con una cuenta de Kakao funciona en los espacios. Algunos inicios de sesión que pasan por otra app, como el de Google, pueden fallar en un espacio. Si pasa, prueba con tu número de teléfono o tu correo.",
"Comprueba en el menú ⋯ del espacio que las notificaciones estén activadas. La mayoría de las apps que usan notificaciones push, como las de mensajería, también te avisan desde un espacio. Si no llegan bien, ve a Ajustes del teléfono → Apps → %1$s → Batería y elige 'Sin restricciones'. Algunas apps pueden no enviar notificaciones desde un espacio.",
"A veces aparece un anuncio de pantalla completa al abrir un espacio, y el espacio se abre al cerrarlo. No aparecen anuncios durante tu primer día (o tus primeras 5 aperturas), cuando el espacio tiene notificaciones nuevas ni cuando vuelves a abrir el mismo espacio antes de 5 minutos. Entre anuncios pasan al menos 3 minutos y se muestran como máximo 15 al día. Algunas pantallas tienen un pequeño banner en la parte inferior.",
"Mira un anuncio hasta el final y durante 1 hora no verás anuncios al abrir espacios. Si ves un segundo ese mismo día, no tendrás anuncios hasta la medianoche. Lo encontrarás debajo de tus espacios en la pantalla de inicio (con 2 o más espacios) y en Configuración. Los banners de la parte inferior de la pantalla seguirán apareciendo.",
"¿Los espacios están totalmente separados?",
"La información de inicio de sesión y los datos de las apps se guardan por separado en cada espacio. Pero para tu teléfono todos los espacios forman parte de la app %1$s, así que el almacenamiento compartido (fotos, descargas), el portapapeles y la información del dispositivo se comparten entre espacios y con la app original. Si necesitas una separación total, como al compartir el teléfono con otra persona, usa 'Añadir usuario' en los ajustes del teléfono.",
"Sin registro ni analíticas. Nunca recopilamos los chats, fotos ni datos de inicio de sesión de tus espacios.",
],
"values-pt-rBR": [
"Toque em ⋯ ao lado de um espaço → 'Ativar bloqueio' e você vai confirmar com sua impressão digital ou bloqueio de tela sempre que abrir, excluir ou redefinir esse espaço. Ele é bloqueado de novo se você desligar a tela ou sair por mais de 30 segundos, e na tela de bloqueio as notificações mostram só 'Você tem uma nova notificação' em vez do conteúdo. Seu celular precisa ter um bloqueio de tela, e é necessário o Android 10 ou mais recente.",
"O login com conta Kakao funciona nos espaços. Alguns logins que passam por outro app, como o do Google, podem falhar em um espaço. Nesse caso, tente entrar com seu número de telefone ou e-mail.",
"Confira no menu ⋯ do espaço se as notificações estão ativadas. A maioria dos apps que usam notificações push, como mensageiros, também avisa a partir de um espaço. Se elas não chegarem direito, vá em Configurações do celular → Apps → %1$s → Bateria e escolha 'Sem restrições'. Alguns apps podem não enviar notificações a partir de um espaço.",
"Às vezes aparece um anúncio em tela cheia quando você abre um espaço, e o espaço abre quando você fecha o anúncio. Não aparecem anúncios no seu primeiro dia (ou nas 5 primeiras aberturas), quando o espaço tem notificações novas ou quando você reabre o mesmo espaço em até 5 minutos. Os anúncios têm pelo menos 3 minutos de intervalo e aparecem no máximo 15 vezes por dia. Algumas telas têm um pequeno banner na parte de baixo.",
"Assista a um anúncio até o fim e nenhum anúncio aparece ao abrir espaços por 1 hora. Assista a um segundo no mesmo dia e fique sem anúncios até a meia-noite. A opção fica abaixo dos seus espaços na tela principal (com 2 ou mais espaços) e em Configurações. Os banners na parte de baixo da tela continuam aparecendo.",
"Os espaços são totalmente separados?",
"As informações de login e os dados dos apps ficam guardados separadamente em cada espaço. Mas, para o celular, todos os espaços fazem parte do app %1$s, então o armazenamento compartilhado (fotos, downloads), a área de transferência e as informações do dispositivo são compartilhados entre os espaços e com o app original. Se você precisa de separação total, como ao dividir o celular com outra pessoa, use 'Adicionar usuário' nas configurações do celular.",
"Sem cadastro e sem análises. Nunca coletamos as conversas, fotos ou dados de login dos seus espaços.",
],
"values-de": [
"Tippe neben einem Bereich auf ⋯ → „Sperre einschalten“. Danach bestätigst du mit Fingerabdruck oder Displaysperre, wenn du den Bereich öffnest, löschst oder zurücksetzt. Er wird wieder gesperrt, wenn du das Display ausschaltest oder ihn länger als 30 Sekunden verlässt, und auf dem Sperrbildschirm zeigen seine Benachrichtigungen nur „Neue Benachrichtigung“ statt des Inhalts. Dein Smartphone braucht eine Displaysperre und Android 10 oder höher.",
"Die Anmeldung mit einem Kakao-Konto funktioniert in Bereichen. Manche Anmeldungen, die über eine andere App laufen, etwa die Google-Anmeldung, können in einem Bereich fehlschlagen. Melde dich dann mit deiner Telefonnummer oder E-Mail-Adresse an.",
"Prüfe im ⋯-Menü neben dem Bereich, ob Benachrichtigungen eingeschaltet sind. Die meisten Apps mit Push-Benachrichtigungen, etwa Messenger, benachrichtigen dich auch aus einem Bereich. Kommen sie unzuverlässig an, öffne Einstellungen → Apps → %1$s → Akku und wähle „Uneingeschränkt“. Manche Apps senden aus einem Bereich keine Benachrichtigungen.",
"Beim Öffnen eines Bereichs erscheint manchmal eine Vollbildwerbung. Schließt du sie, öffnet sich der Bereich. Keine Werbung gibt es am ersten Tag (oder bei den ersten 5 Öffnungen), wenn der Bereich neue Benachrichtigungen hat oder wenn du denselben Bereich innerhalb von 5 Minuten wieder öffnest. Zwischen zwei Werbungen liegen mindestens 3 Minuten, höchstens 15 pro Tag. Manche Bildschirme haben unten ein kleines Werbebanner.",
"Sieh dir eine Werbung bis zum Ende an, dann erscheint 1 Stunde lang keine Werbung beim Öffnen von Bereichen. Siehst du am selben Tag eine zweite, bist du bis Mitternacht werbefrei. Du findest das unter deinen Bereichen auf der Startseite (ab 2 Bereichen) und in den Einstellungen. Werbebanner unten auf dem Bildschirm erscheinen weiterhin.",
"Sind Bereiche vollständig getrennt?",
"Anmeldedaten und App-Daten werden für jeden Bereich getrennt gespeichert. Für dein Smartphone gehören aber alle Bereiche zur App %1$s. Daher werden gemeinsamer Speicher wie Fotos und Downloads, die Zwischenablage und Geräteinformationen zwischen Bereichen und mit der Original-App geteilt. Brauchst du eine vollständige Trennung, etwa wenn du das Smartphone mit jemandem teilst, nutze „Nutzer hinzufügen“ in den Einstellungen des Smartphones.",
"Ohne Anmeldung und ohne Analyse. Chats, Fotos und Anmeldedaten in deinen Bereichen erfassen wir nie.",
],
"values-fr": [
"Touchez ⋯ à côté d'un espace → « Activer le verrouillage » : vous devrez confirmer avec votre empreinte digitale ou le verrouillage de l'écran pour ouvrir, supprimer ou réinitialiser cet espace. Il se verrouille à nouveau si vous éteignez l'écran ou le quittez plus de 30 secondes, et sur l'écran de verrouillage ses notifications n'affichent que « Nouvelle notification » au lieu de leur contenu. Votre téléphone doit avoir un verrouillage de l'écran et Android 10 ou version ultérieure.",
"La connexion avec un compte Kakao fonctionne dans les espaces. Certaines connexions qui passent par une autre application, comme Google, peuvent échouer dans un espace. Dans ce cas, connectez-vous avec votre numéro de téléphone ou votre adresse e-mail.",
"Vérifiez dans le menu ⋯ de l'espace que les notifications sont activées. La plupart des applications qui utilisent les notifications push, comme les messageries, vous préviennent aussi depuis un espace. Si elles arrivent mal, ouvrez Paramètres → Applications → %1$s → Batterie et choisissez « Non restreinte ». Certaines applications peuvent ne pas envoyer de notifications depuis un espace.",
"Une publicité plein écran s'affiche parfois à l'ouverture d'un espace, qui s'ouvre quand vous la fermez. Aucune publicité pendant votre premier jour (ou vos 5 premières ouvertures), quand l'espace a de nouvelles notifications ou quand vous rouvrez le même espace dans les 5 minutes. Les publicités sont espacées d'au moins 3 minutes, 15 par jour au maximum. Certains écrans ont une petite bannière en bas.",
"Regardez une publicité jusqu'au bout et aucune publicité ne s'affiche à l'ouverture des espaces pendant 1 heure. Regardez-en une deuxième le même jour et vous êtes tranquille jusqu'à minuit. L'option se trouve sous vos espaces sur la page d'accueil (à partir de 2 espaces) et dans les paramètres. Les bannières en bas de l'écran restent affichées.",
"Les espaces sont-ils totalement séparés ?",
"Les informations de connexion et les données des applications sont conservées séparément pour chaque espace. Mais pour votre téléphone, tous les espaces font partie de la seule application %1$s : le stockage partagé (photos, téléchargements), le presse-papiers et les informations de l'appareil sont donc partagés entre les espaces et avec l'application d'origine. Si vous avez besoin d'une séparation totale, comme pour partager le téléphone avec quelqu'un, utilisez « Ajouter un utilisateur » dans les paramètres du téléphone.",
"Sans inscription ni statistiques. Nous ne collectons jamais les discussions, photos ou identifiants de vos espaces.",
],
"values-it": [
"Tocca ⋯ accanto a uno spazio → 'Attiva blocco': dovrai confermare con l'impronta o il blocco schermo ogni volta che apri, elimini o ripristini quello spazio. Si blocca di nuovo se spegni lo schermo o esci per più di 30 secondi, e nella schermata di blocco le sue notifiche mostrano solo 'Nuova notifica' invece del contenuto. Il telefono deve avere un blocco schermo ed è richiesto Android 10 o versioni successive.",
"L'accesso con un account Kakao funziona negli spazi. Alcuni accessi che passano da un'altra app, come quello con Google, possono non riuscire in uno spazio. In quel caso prova ad accedere con il numero di telefono o l'email.",
"Controlla nel menu ⋯ dello spazio che le notifiche siano attive. La maggior parte delle app che usano le notifiche push, come quelle di messaggistica, ti avvisa anche da uno spazio. Se non arrivano bene, vai in Impostazioni → App → %1$s → Batteria e scegli 'Senza restrizioni'. Alcune app potrebbero non inviare notifiche da uno spazio.",
"A volte, quando apri uno spazio, compare un annuncio a schermo intero e lo spazio si apre quando lo chiudi. Nessun annuncio il primo giorno (o le prime 5 aperture), quando lo spazio ha nuove notifiche o quando riapri lo stesso spazio entro 5 minuti. Tra un annuncio e l'altro passano almeno 3 minuti, al massimo 15 al giorno. Alcune schermate hanno un piccolo banner in basso.",
"Guarda un annuncio fino alla fine e per 1 ora non vedrai annunci quando apri gli spazi. Guardane un secondo nello stesso giorno e resti senza annunci fino a mezzanotte. Lo trovi sotto i tuoi spazi nella schermata Home (con 2 o più spazi) e nelle impostazioni. I banner in fondo allo schermo restano visibili.",
"Gli spazi sono completamente separati?",
"Le informazioni di accesso e i dati delle app sono conservati separatamente per ogni spazio. Per il telefono, però, tutti gli spazi fanno parte dell'unica app %1$s: lo spazio di archiviazione condiviso (foto, download), gli appunti e le informazioni del dispositivo sono quindi condivisi tra gli spazi e con l'app originale. Se ti serve una separazione completa, come quando condividi il telefono con un'altra persona, usa 'Aggiungi utente' nelle impostazioni del telefono.",
"Nessuna registrazione né statistiche. Non raccogliamo mai chat, foto o dati di accesso dei tuoi spazi.",
],
"values-ru": [
"Нажмите ⋯ рядом с пространством → «Включить блокировку», и при открытии, удалении или сбросе этого пространства нужно будет подтверждать действие отпечатком пальца или блокировкой экрана. Оно снова блокируется, если вы выключите экран или уйдёте из него больше чем на 30 секунд, а на экране блокировки его уведомления показывают только «Новое уведомление» без содержимого. На телефоне должна быть настроена блокировка экрана, нужен Android 10 или более поздняя версия.",
"Вход через аккаунт Kakao в пространствах работает. Некоторые способы входа через другое приложение, например через Google, в пространстве могут не сработать. Тогда попробуйте войти по номеру телефона или электронной почте.",
"Проверьте в меню ⋯ рядом с пространством, что уведомления включены. Большинство приложений с push-уведомлениями, например мессенджеры, присылают их и из пространства. Если уведомления приходят нестабильно, откройте Настройки → Приложения → %1$s → Батарея и выберите «Без ограничений». Некоторые приложения могут не присылать уведомления из пространства.",
"Иногда при открытии пространства показывается полноэкранная реклама, а после её закрытия пространство открывается. Рекламы нет в первый день (или первые 5 открытий), когда в пространстве есть новые уведомления, и когда вы снова открываете то же пространство в течение 5 минут. Между показами не меньше 3 минут, не больше 15 раз в день. На некоторых экранах внизу есть небольшой баннер.",
"Досмотрите рекламу до конца, и 1 час при открытии пространств рекламы не будет. Посмотрите вторую в тот же день, и рекламы не будет до полуночи. Эта кнопка есть под списком пространств на главном экране (если их 2 или больше) и в настройках. Баннеры внизу экрана останутся.",
"Пространства полностью разделены?",
"Данные входа и данные приложений хранятся отдельно для каждого пространства. Но для телефона все пространства — это одно приложение %1$s, поэтому общее хранилище (фото, загрузки), буфер обмена и сведения об устройстве общие для всех пространств и для исходного приложения. Если нужно полное разделение, как при использовании телефона несколькими людьми, воспользуйтесь пунктом «Добавить пользователя» в настройках телефона.",
"Без регистрации и аналитики. Мы никогда не собираем чаты, фото и данные входа из ваших пространств.",
],
"values-in": [
"Ketuk ⋯ di samping ruang → 'Aktifkan kunci', lalu Anda perlu konfirmasi dengan sidik jari atau kunci layar setiap kali membuka, menghapus, atau mereset ruang itu. Ruang akan terkunci lagi jika Anda mematikan layar atau meninggalkannya lebih dari 30 detik, dan notifikasinya di layar kunci hanya menampilkan 'Ada notifikasi baru' tanpa isinya. Ponsel Anda harus memiliki kunci layar dan menggunakan Android 10 atau yang lebih baru.",
"Masuk dengan akun Kakao bisa dilakukan di ruang. Beberapa cara masuk yang melewati aplikasi lain, seperti masuk dengan Google, mungkin gagal di ruang. Jika begitu, coba masuk dengan nomor telepon atau email.",
"Periksa di menu ⋯ ruang apakah notifikasi aktif. Sebagian besar aplikasi yang memakai notifikasi push, seperti aplikasi pesan, juga mengirim notifikasi dari ruang. Jika notifikasi tidak lancar, buka Setelan ponsel → Aplikasi → %1$s → Baterai lalu pilih 'Tidak dibatasi'. Beberapa aplikasi mungkin tidak mengirim notifikasi dari ruang.",
"Kadang iklan layar penuh muncul saat Anda membuka ruang, dan ruang terbuka setelah iklan ditutup. Tidak ada iklan pada hari pertama (atau 5 kali pertama membuka), saat ruang punya notifikasi baru, atau saat Anda membuka ruang yang sama lagi dalam 5 menit. Jarak antar-iklan minimal 3 menit, maksimal 15 kali sehari. Beberapa layar memiliki iklan banner kecil di bagian bawah.",
"Tonton satu iklan sampai selesai dan tidak ada iklan saat membuka ruang selama 1 jam. Tonton yang kedua pada hari yang sama dan Anda bebas iklan sampai tengah malam. Pilihan ini ada di bawah daftar ruang di beranda (jika ada 2 ruang atau lebih) dan di setelan. Iklan banner di bagian bawah layar tetap muncul.",
"Apakah ruang benar-benar terpisah?",
"Info masuk dan data aplikasi disimpan terpisah untuk setiap ruang. Namun bagi ponsel, semua ruang adalah bagian dari satu aplikasi %1$s, sehingga penyimpanan bersama seperti foto dan unduhan, papan klip, serta info perangkat dipakai bersama antar-ruang dan dengan aplikasi aslinya. Jika Anda butuh pemisahan penuh, seperti saat berbagi ponsel dengan orang lain, gunakan 'Tambahkan pengguna' di setelan ponsel.",
"Tanpa daftar dan tanpa analitik. Kami tidak pernah mengumpulkan chat, foto, atau info masuk di ruang Anda.",
],
"values-vi": [
"Nhấn ⋯ bên cạnh không gian → 'Bật khóa', sau đó mỗi lần mở, xóa hoặc đặt lại không gian đó bạn sẽ xác nhận bằng vân tay hoặc khóa màn hình. Không gian sẽ khóa lại nếu bạn tắt màn hình hoặc rời đi quá 30 giây, và trên màn hình khóa, thông báo của nó chỉ hiện 'Có thông báo mới' thay cho nội dung. Điện thoại cần có khóa màn hình và chạy Android 10 trở lên.",
"Đăng nhập bằng tài khoản Kakao vẫn dùng được trong không gian. Một số cách đăng nhập đi qua ứng dụng khác, như đăng nhập Google, có thể không thành công trong không gian. Khi đó, hãy thử đăng nhập bằng số điện thoại hoặc email.",
"Hãy kiểm tra trong menu ⋯ của không gian xem thông báo đã bật chưa. Hầu hết ứng dụng dùng thông báo đẩy, như ứng dụng nhắn tin, cũng gửi thông báo từ không gian. Nếu thông báo đến không đều, vào Cài đặt điện thoại → Ứng dụng → %1$s → Pin và chọn 'Không hạn chế'. Một số ứng dụng có thể không gửi thông báo từ không gian.",
"Thỉnh thoảng sẽ có quảng cáo toàn màn hình khi bạn mở không gian, và không gian sẽ mở khi bạn đóng quảng cáo. Không có quảng cáo trong ngày đầu tiên (hoặc 5 lần mở đầu tiên), khi không gian có thông báo mới, hoặc khi bạn mở lại cùng không gian trong vòng 5 phút. Các quảng cáo cách nhau ít nhất 3 phút, tối đa 15 lần mỗi ngày. Một số màn hình có quảng cáo biểu ngữ nhỏ ở cuối.",
"Xem hết một quảng cáo và trong 1 giờ sẽ không có quảng cáo khi bạn mở không gian. Xem thêm lần thứ hai trong ngày để không có quảng cáo đến nửa đêm. Bạn sẽ thấy mục này bên dưới danh sách không gian ở trang chủ (khi có từ 2 không gian) và trong cài đặt. Quảng cáo biểu ngữ ở cuối màn hình vẫn xuất hiện.",
"Các không gian có tách biệt hoàn toàn không?",
"Thông tin đăng nhập và dữ liệu ứng dụng được lưu riêng cho từng không gian. Nhưng với điện thoại, mọi không gian đều thuộc một ứng dụng %1$s, nên bộ nhớ dùng chung như ảnh và tệp tải xuống, bảng nhớ tạm và thông tin thiết bị được dùng chung giữa các không gian và với ứng dụng gốc. Nếu cần tách biệt hoàn toàn, như khi dùng chung điện thoại với người khác, hãy dùng 'Thêm người dùng' trong cài đặt điện thoại.",
"Không cần đăng ký, không phân tích. Chúng tôi không bao giờ thu thập tin nhắn, ảnh hay thông tin đăng nhập trong không gian của bạn.",
],
"values-th": [
"แตะ ⋯ ข้างพื้นที่ → 'เปิดการล็อก' แล้วคุณจะต้องยืนยันด้วยลายนิ้วมือหรือการล็อกหน้าจอทุกครั้งที่เปิด ลบ หรือรีเซ็ตพื้นที่นั้น พื้นที่จะล็อกอีกครั้งหากคุณปิดหน้าจอหรือออกไปนานกว่า 30 วินาที และการแจ้งเตือนบนหน้าจอล็อกจะแสดงเพียง 'มีการแจ้งเตือนใหม่' แทนเนื้อหา โทรศัพท์ต้องตั้งค่าการล็อกหน้าจอไว้ และต้องใช้ Android 10 ขึ้นไป",
"การเข้าสู่ระบบด้วยบัญชี Kakao ใช้ได้ในพื้นที่ การเข้าสู่ระบบบางแบบที่ต้องผ่านแอปอื่น เช่น การเข้าสู่ระบบด้วย Google อาจล้มเหลวในพื้นที่ หากเป็นเช่นนั้น ให้ลองเข้าสู่ระบบด้วยหมายเลขโทรศัพท์หรืออีเมล",
"ตรวจสอบในเมนู ⋯ ของพื้นที่ว่าเปิดการแจ้งเตือนไว้หรือไม่ แอปส่วนใหญ่ที่ใช้การแจ้งเตือนแบบพุช เช่น แอปแชท จะแจ้งเตือนจากพื้นที่ได้เช่นกัน หากการแจ้งเตือนมาไม่สม่ำเสมอ ให้ไปที่การตั้งค่าโทรศัพท์ → แอป → %1$s → แบตเตอรี่ แล้วเลือก 'ไม่จำกัด' บางแอปอาจไม่ส่งการแจ้งเตือนจากพื้นที่",
"บางครั้งจะมีโฆษณาเต็มหน้าจอเมื่อคุณเปิดพื้นที่ และพื้นที่จะเปิดเมื่อคุณปิดโฆษณา จะไม่มีโฆษณาในวันแรก (หรือการเปิด 5 ครั้งแรก) เมื่อพื้นที่มีการแจ้งเตือนใหม่ หรือเมื่อคุณเปิดพื้นที่เดิมซ้ำภายใน 5 นาที โฆษณาแต่ละครั้งห่างกันอย่างน้อย 3 นาที และแสดงไม่เกิน 15 ครั้งต่อวัน บางหน้าจอมีโฆษณาแบนเนอร์เล็ก ๆ ที่ด้านล่าง",
"ดูโฆษณาให้จบ 1 ครั้ง แล้วจะไม่มีโฆษณาเมื่อเปิดพื้นที่เป็นเวลา 1 ชั่วโมง ดูครั้งที่สองในวันเดียวกันเพื่อใช้แบบไม่มีโฆษณาจนถึงเที่ยงคืน ตัวเลือกนี้อยู่ใต้รายการพื้นที่ในหน้าหลัก (เมื่อมีพื้นที่ 2 รายการขึ้นไป) และในการตั้งค่า โฆษณาแบนเนอร์ที่ด้านล่างของหน้าจอจะยังแสดงอยู่",
"พื้นที่แต่ละอันแยกกันโดยสมบูรณ์ไหม",
"ข้อมูลการเข้าสู่ระบบและข้อมูลแอปจะเก็บแยกกันในแต่ละพื้นที่ แต่สำหรับโทรศัพท์ ทุกพื้นที่เป็นส่วนหนึ่งของแอป %1$s แอปเดียว ดังนั้นพื้นที่เก็บข้อมูลที่ใช้ร่วมกัน เช่น รูปภาพและไฟล์ดาวน์โหลด คลิปบอร์ด และข้อมูลอุปกรณ์ จะใช้ร่วมกันระหว่างพื้นที่และกับแอปต้นฉบับ หากต้องการแยกกันโดยสมบูรณ์ เช่น เมื่อใช้โทรศัพท์ร่วมกับผู้อื่น ให้ใช้ 'เพิ่มผู้ใช้' ในการตั้งค่าโทรศัพท์",
"ไม่ต้องสมัครสมาชิก ไม่มีการวิเคราะห์ข้อมูล เราไม่เก็บแชท รูปภาพ หรือข้อมูลการเข้าสู่ระบบในพื้นที่ของคุณ",
],
"values-tr": [
"Bir alanın yanındaki ⋯ → 'Kilidi etkinleştir' seçeneğine dokun; o alanı her açtığında, sildiğinde veya sıfırladığında parmak izin ya da ekran kilidinle doğrulaman gerekir. Ekranı kapatırsan veya 30 saniyeden uzun süre ayrılırsan yeniden kilitlenir; kilit ekranında bildirimleri içerik yerine yalnızca 'Yeni bildirim var' gösterir. Telefonunda ekran kilidi olmalı ve Android 10 veya üzeri gerekir.",
"Kakao hesabıyla giriş alanlarda çalışır. Google ile giriş gibi başka bir uygulama üzerinden yapılan bazı girişler alanda başarısız olabilir. Böyle olursa telefon numaran veya e-postanla giriş yapmayı dene.",
"Alanın yanındaki ⋯ menüsünden bildirimlerin açık olduğunu kontrol et. Mesajlaşma uygulamaları gibi anlık bildirim kullanan uygulamaların çoğu alandan da bildirim gönderir. Bildirimler düzgün gelmiyorsa telefon Ayarlar → Uygulamalar → %1$s → Pil bölümünden 'Kısıtlamasız'ı seç. Bazı uygulamalar alandan bildirim göndermeyebilir.",
"Bir alanı açtığında bazen tam ekran reklam çıkar; reklamı kapatınca alan açılır. İlk gününde (veya ilk 5 açılışta), alanda yeni bildirim olduğunda ya da aynı alanı 5 dakika içinde yeniden açtığında reklam çıkmaz. Reklamlar arasında en az 3 dakika olur ve günde en fazla 15 kez gösterilir. Bazı ekranların altında küçük bir banner reklam vardır.",
"Bir reklamı sonuna kadar izle, 1 saat boyunca alanları açarken reklam çıkmaz. Aynı gün ikincisini izlersen gece yarısına kadar reklamsız kullanırsın. Bunu ana sayfada alanlarının altında (2 veya daha fazla alan varsa) ve ayarlarda bulabilirsin. Ekranın altındaki banner reklamlar yine görünür.",
"Alanlar birbirinden tamamen ayrı mı?",
"Giriş bilgileri ve uygulama verileri her alan için ayrı saklanır. Ancak telefon açısından tüm alanlar tek bir %1$s uygulamasıdır; bu yüzden fotoğraflar ve indirilenler gibi ortak depolama, pano ve cihaz bilgileri alanlar arasında ve orijinal uygulamayla paylaşılır. Telefonu başka biriyle paylaşır gibi tam ayrım istiyorsan telefon ayarlarındaki 'Kullanıcı ekle'yi kullan.",
"Üyelik yok, analiz yok. Alanlarındaki sohbetleri, fotoğrafları ve giriş bilgilerini asla toplamayız.",
],
}
def esc(t): return t.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
for d, vals in T.items():
    assert len(vals) == len(K), d
    v = dict(zip(K, vals))
    p = RES / d / "strings_screens.xml"; s = p.read_text()
    for k in ["a4", "a6", "a8", "a12", "a13"]:
        name = f"settings_faq_{k}"
        s, n = re.subn(rf'(<string name="{name}">).*?(</string>)', lambda m: m.group(1) + esc(v[k]) + m.group(2), s, flags=re.S)
        assert n == 1, (d, name)
    s, n = re.subn(r'(<string name="welcome_feature_local_body">).*?(</string>)', lambda m: m.group(1) + esc(v["welcome"]) + m.group(2), s, flags=re.S)
    assert n == 1, (d, "welcome")
    if 'name="settings_faq_q15"' not in s:
        m = re.search(r'    <string name="settings_faq_a14">.*?</string>\n', s, flags=re.S)
        add = f'    <string name="settings_faq_q15">{esc(v["q15"])}</string>\n    <string name="settings_faq_a15">{esc(v["a15"])}</string>\n'
        s = s[:m.end()] + add + s[m.end():]
    p.write_text(s)
print("ok", len(T))
