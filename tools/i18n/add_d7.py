# D7 문자열 (링크 규칙·파일 공유) 14개 언어에 추가
import re, sys
# keys: always, opened, title, desc, hint, empty, remove, photo1, photoN, file1, fileN, preparing, toobig, failed
L = {
'': ["Always open %1$s links here","Opened in %1$s","Link rules","Sites that always open in the same space",
     "Links from these sites open straight in their space. Remove one to choose again.",
     "None yet. When you open a shared link in a space, tick \"Always open … links here\" before picking the space.",
     "Remove %1$s","%d photo","%d photos","%d file","%d files","Getting files ready…","Too large to share at once (up to %1$s)","Couldn't read the shared file"],
'ko': ["%1$s 링크는 항상 여기서 열기","%1$s에서 열었어요","링크 규칙","항상 같은 공간에서 여는 주소",
     "이 주소의 링크는 바로 그 공간에서 열려요. 지우면 다시 고를 수 있어요.",
     "아직 없어요. 공유받은 링크를 공간에서 열 때, 공간을 고르기 전에 '항상 여기서 열기'를 켜 보세요.",
     "%1$s 규칙 지우기","사진 %d장","사진 %d장","파일 %d개","파일 %d개","파일 준비 중…","한 번에 %1$s까지 보낼 수 있어요","공유한 파일을 읽지 못했어요"],
'ja': ["%1$s のリンクはいつもここで開く","%1$s で開きました","リンクのルール","いつも同じスペースで開くサイト",
     "これらのサイトのリンクはそのスペースですぐ開きます。削除するとまた選べます。",
     "まだありません。共有されたリンクをスペースで開くとき、スペースを選ぶ前に「いつもここで開く」をオンにしてください。",
     "%1$s のルールを削除","写真%d枚","写真%d枚","ファイル%d個","ファイル%d個","ファイルを準備中…","一度に送れるのは%1$sまでです","共有されたファイルを読み込めませんでした"],
'zh-rTW': ["%1$s 的連結一律在這裡開啟","已在 %1$s 開啟","連結規則","一律在同一個空間開啟的網站",
     "這些網站的連結會直接在該空間開啟。刪除後即可重新選擇。",
     "目前沒有。在空間中開啟分享的連結時，選擇空間前先勾選「一律在這裡開啟」。",
     "刪除 %1$s 的規則","%d 張相片","%d 張相片","%d 個檔案","%d 個檔案","正在準備檔案…","一次最多只能分享 %1$s","無法讀取分享的檔案"],
'de': ["Links von %1$s immer hier öffnen","In %1$s geöffnet","Link-Regeln","Websites, die immer im selben Bereich öffnen",
     "Links dieser Websites öffnen direkt in ihrem Bereich. Entferne eine Regel, um wieder zu wählen.",
     "Noch keine. Wenn du einen geteilten Link in einem Bereich öffnest, aktiviere vor der Auswahl „Links … immer hier öffnen“.",
     "%1$s entfernen","%d Foto","%d Fotos","%d Datei","%d Dateien","Dateien werden vorbereitet…","Zu groß zum Teilen (max. %1$s)","Die geteilte Datei konnte nicht gelesen werden"],
'es': ["Abrir siempre aquí los enlaces de %1$s","Abierto en %1$s","Reglas de enlaces","Sitios que siempre se abren en el mismo espacio",
     "Los enlaces de estos sitios se abren directamente en su espacio. Elimina una regla para volver a elegir.",
     "Aún no hay. Al abrir un enlace compartido en un espacio, marca \"Abrir siempre aquí…\" antes de elegir el espacio.",
     "Eliminar %1$s","%d foto","%d fotos","%d archivo","%d archivos","Preparando archivos…","Demasiado grande para compartir (máx. %1$s)","No se pudo leer el archivo compartido"],
'fr': ["Toujours ouvrir ici les liens de %1$s","Ouvert dans %1$s","Règles de liens","Sites toujours ouverts dans le même espace",
     "Les liens de ces sites s'ouvrent directement dans leur espace. Supprimez une règle pour choisir à nouveau.",
     "Aucune pour l'instant. Quand vous ouvrez un lien partagé dans un espace, cochez « Toujours ouvrir ici… » avant de choisir l'espace.",
     "Supprimer %1$s","%d photo","%d photos","%d fichier","%d fichiers","Préparation des fichiers…","Trop volumineux pour être partagé (max. %1$s)","Impossible de lire le fichier partagé"],
'it': ["Apri sempre qui i link di %1$s","Aperto in %1$s","Regole dei link","Siti che si aprono sempre nello stesso spazio",
     "I link di questi siti si aprono direttamente nel loro spazio. Rimuovi una regola per scegliere di nuovo.",
     "Ancora nessuna. Quando apri un link condiviso in uno spazio, spunta \"Apri sempre qui…\" prima di scegliere lo spazio.",
     "Rimuovi %1$s","%d foto","%d foto","%d file","%d file","Preparazione dei file…","Troppo grande da condividere (max %1$s)","Impossibile leggere il file condiviso"],
'pt-rBR': ["Sempre abrir aqui os links de %1$s","Aberto em %1$s","Regras de links","Sites que sempre abrem no mesmo espaço",
     "Os links desses sites abrem direto no espaço deles. Remova uma regra para escolher de novo.",
     "Nenhuma ainda. Ao abrir um link compartilhado em um espaço, marque \"Sempre abrir aqui…\" antes de escolher o espaço.",
     "Remover %1$s","%d foto","%d fotos","%d arquivo","%d arquivos","Preparando arquivos…","Grande demais para compartilhar (até %1$s)","Não foi possível ler o arquivo compartilhado"],
'ru': ["Всегда открывать ссылки %1$s здесь","Открыто в %1$s","Правила ссылок","Сайты, которые всегда открываются в одном пространстве",
     "Ссылки с этих сайтов сразу открываются в своём пространстве. Удалите правило, чтобы снова выбирать.",
     "Пока нет. Открывая ссылку в пространстве, отметьте «Всегда открывать… здесь» перед выбором пространства.",
     "Удалить %1$s",("%d фото","%d фото","%d фото","%d фото"),None,("%d файл","%d файла","%d файлов","%d файла"),None,"Подготовка файлов…","Слишком большой файл (до %1$s)","Не удалось прочитать файл"],
'tr': ["%1$s bağlantılarını her zaman burada aç","%1$s içinde açıldı","Bağlantı kuralları","Hep aynı alanda açılan siteler",
     "Bu sitelerin bağlantıları doğrudan kendi alanında açılır. Yeniden seçmek için kuralı kaldırın.",
     "Henüz yok. Paylaşılan bir bağlantıyı alanda açarken, alanı seçmeden önce \"Her zaman burada aç\" seçeneğini işaretleyin.",
     "%1$s kaldır","%d fotoğraf","%d fotoğraf","%d dosya","%d dosya","Dosyalar hazırlanıyor…","Bir kerede paylaşmak için çok büyük (en fazla %1$s)","Paylaşılan dosya okunamadı"],
'vi': ["Luôn mở liên kết %1$s ở đây","Đã mở trong %1$s","Quy tắc liên kết","Trang luôn mở trong cùng một không gian",
     "Liên kết từ các trang này mở thẳng trong không gian của chúng. Xóa quy tắc để chọn lại.",
     "Chưa có. Khi mở liên kết được chia sẻ trong không gian, hãy đánh dấu \"Luôn mở… ở đây\" trước khi chọn không gian.",
     "Xóa %1$s","%d ảnh","%d ảnh","%d tệp","%d tệp","Đang chuẩn bị tệp…","Quá lớn để chia sẻ một lần (tối đa %1$s)","Không đọc được tệp được chia sẻ"],
'th': ["เปิดลิงก์ %1$s ที่นี่เสมอ","เปิดใน %1$s แล้ว","กฎลิงก์","เว็บไซต์ที่เปิดในพื้นที่เดิมเสมอ",
     "ลิงก์จากเว็บไซต์เหล่านี้จะเปิดในพื้นที่นั้นทันที ลบกฎเพื่อเลือกใหม่",
     "ยังไม่มี เมื่อเปิดลิงก์ที่แชร์ในพื้นที่ ให้เลือก \"เปิด… ที่นี่เสมอ\" ก่อนเลือกพื้นที่",
     "ลบ %1$s","รูปภาพ %d รูป","รูปภาพ %d รูป","ไฟล์ %d ไฟล์","ไฟล์ %d ไฟล์","กำลังเตรียมไฟล์…","ไฟล์ใหญ่เกินไป (สูงสุด %1$s)","อ่านไฟล์ที่แชร์ไม่ได้"],
'in': ["Selalu buka tautan %1$s di sini","Dibuka di %1$s","Aturan tautan","Situs yang selalu dibuka di ruang yang sama",
     "Tautan dari situs ini langsung dibuka di ruangnya. Hapus aturan untuk memilih lagi.",
     "Belum ada. Saat membuka tautan yang dibagikan di ruang, centang \"Selalu buka… di sini\" sebelum memilih ruang.",
     "Hapus %1$s","%d foto","%d foto","%d file","%d file","Menyiapkan file…","Terlalu besar untuk dibagikan (maks. %1$s)","Tidak dapat membaca file yang dibagikan"],
}
def esc(t): return t.replace('&','&amp;').replace('<','&lt;').replace("'", "\\'").replace('"','\\"')
def plural(name, v, many_form):
    if many_form:
        qs = ['one','few','many','other']; items = ''.join(f'\n        <item quantity="{q}">{esc(x)}</item>' for q,x in zip(qs,v))
    else:
        one, other = v
        # 수를 나누지 않는 언어(ko, ja, zh, th, vi, in)는 other 만
        items = (f'\n        <item quantity="one">{esc(one)}</item>' if LOC not in ('ko','ja','zh-rTW','th','vi','in') else '') + f'\n        <item quantity="other">{esc(other)}</item>'
    return f'    <plurals name="{name}">{items}\n    </plurals>\n'
for loc, v in L.items():
    LOC = loc
    p = f'app/src/main/res/values{"-"+loc if loc else ""}/strings_screens.xml'
    s = open(p).read()
    if 'link_rules_title' in s: continue
    names = ['link_rule_always','link_rule_opened','link_rules_title','link_rules_desc','link_rules_hint','link_rules_empty','link_rules_remove']
    out = ''.join(f'    <string name="{n}">{esc(x)}</string>\n' for n,x in zip(names, v[:7]))
    if isinstance(v[7], tuple):
        out += plural('share_photos', v[7], True) + plural('share_files', v[9], True)
    else:
        out += plural('share_photos', (v[7], v[8]), False) + plural('share_files', (v[9], v[10]), False)
    out += f'    <string name="share_preparing">{esc(v[11])}</string>\n    <string name="share_too_big">{esc(v[12])}</string>\n    <string name="share_failed">{esc(v[13])}</string>\n'
    s = s.replace('</resources>', out + '</resources>')
    open(p, 'w').write(s)
    print('ok', loc or 'default')
