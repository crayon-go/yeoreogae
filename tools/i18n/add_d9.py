# D9 추가 문자열: 함께 쓰는 공간에서 앱 하나를 지울 때의 확인 문구 (14개 언어)
# %1$s = 지울 공간 이름, %2$s = 남는 공간(들) 이름
L = {
'': "Only %1$s and its app data will be deleted. %2$s stays in this space, along with the account logins you share.",
'ko': "%1$s 앱과 그 데이터만 지워져요. 이 공간의 계정 로그인과 함께 쓰던 앱(%2$s)은 그대로예요.",
'ja': "%1$s とそのアプリのデータだけが削除されます。一緒に使っている %2$s と、このスペースのアカウントのログインはそのままです。",
'zh-rTW': "只會刪除 %1$s 及其應用程式資料。一起使用的 %2$s 和這個空間的帳號登入都會保留。",
'de': "Nur %1$s und die Daten dieser App werden gelöscht. %2$s bleibt in diesem Bereich, ebenso die gemeinsamen Konto-Anmeldungen.",
'es': "Solo se eliminarán %1$s y los datos de esa app. %2$s se queda en este espacio, junto con las sesiones de cuenta compartidas.",
'pt-rBR': "Só %1$s e os dados desse app serão excluídos. %2$s continua neste espaço, junto com os logins de conta compartilhados.",
'fr': "Seuls %1$s et les données de cette appli seront supprimés. %2$s reste dans cet espace, avec les connexions de compte partagées.",
'it': "Verranno eliminati solo %1$s e i dati di quell'app. %2$s resta in questo spazio, insieme agli accessi agli account condivisi.",
'ru': "Будут удалены только %1$s и данные этого приложения. %2$s останется в этом пространстве вместе с общими входами в аккаунты.",
'tr': "Yalnızca %1$s ve bu uygulamanın verileri silinir. %2$s bu alanda kalır, paylaşılan hesap girişleri de korunur.",
'vi': "Chỉ %1$s và dữ liệu của ứng dụng đó bị xóa. %2$s vẫn ở trong không gian này, cùng với các đăng nhập tài khoản dùng chung.",
'th': "จะลบเฉพาะ %1$s และข้อมูลของแอปนั้น %2$s ยังอยู่ในพื้นที่นี้ พร้อมการเข้าสู่ระบบบัญชีที่ใช้ร่วมกัน",
'in': "Hanya %1$s dan data aplikasinya yang dihapus. %2$s tetap ada di ruang ini, begitu juga login akun yang dipakai bersama.",
}
def esc(t): return t.replace('&','&amp;').replace('<','&lt;').replace("'", "\\'").replace('"','\\"')
for loc, v in L.items():
    p = f'app/src/main/res/values{"-"+loc if loc else ""}/strings_screens.xml'
    s = open(p).read()
    if 'together_delete_message' in s: continue
    s = s.replace('</resources>', f'    <string name="together_delete_message">{esc(v)}</string>\n</resources>')
    open(p,'w').write(s); print('ok', loc or 'default')
