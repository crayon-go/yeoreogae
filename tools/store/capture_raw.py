"""언어별 스토어 스크린샷 원본(raw) 5장을 에뮬레이터에서 찍는다.

사용: python3 -I tools/store/capture_raw.py <serial> <Play 언어 코드> [<Play 언어 코드> ...]
예)   python3 -I tools/store/capture_raw.py emulator-5556 ja-JP zh-TW es-419
태블릿: 맨 앞에 --tablet → 화면을 10인치 태블릿(1600x2560, 320dpi)으로 바꿔 찍고 끝나면 되돌린다.
      결과는 store/screenshots/raw-tablet-<코드>/ (make_screenshots.py ... tablet 로 1440x2560 을 만든다)

준비 (한 번):
- 개인판 debug(kr.yeoreogae.app)에 데모 공간 5개: 오늘 할 일 1개(이름 없음), 민트 채팅·민트 메모 각각 '업무'·'개인' 이름 2개,
  최근에 연 공간 3개. debug 빌드여야 run-as 로 공간 이름을 언어마다 바꿀 수 있다.
- Play 판 debug(com.mintchoco.yeoreogae): 환영 화면용. 매번 데이터를 지우고 연다(테스트 광고 ID, 광고는 환영 화면에 안 나옴).
결과: store/screenshots/raw-<코드>/{home,create,sheet,home_dark,welcome}.png
"""
import html
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
PERSONAL, PLAY = "kr.yeoreogae.app", "com.mintchoco.yeoreogae"
MAIN = "kr.yeoreogae.ui.MainActivity"
# Play 언어 코드 → (Android 로캘, values 폴더 접미사)
LOCALES = {
    "ja-JP": ("ja-JP", "ja"), "zh-TW": ("zh-TW", "zh-rTW"), "es-419": ("es-419", "es"), "pt-BR": ("pt-BR", "pt-rBR"),
    "de-DE": ("de-DE", "de"), "fr-FR": ("fr-FR", "fr"), "it-IT": ("it-IT", "it"), "ru-RU": ("ru-RU", "ru"),
    "id": ("id-ID", "in"), "vi": ("vi-VN", "vi"), "th": ("th-TH", "th"), "tr-TR": ("tr-TR", "tr"),
    "en-US": ("en-US", None), "ko-KR": ("ko-KR", "ko"),
}


def sh(serial, *args, check=False, **kw):
    return subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True, check=check, **kw)


def strings(q):
    """values(영어) 위에 values-<q> 를 덮은 name → 문자열"""
    out = {}
    for d in ["values"] + ([f"values-{q}"] if q else []):
        for f in (RES / d).glob("strings*.xml"):
            for e in ET.parse(f).getroot():
                if e.tag == "string":
                    out[e.get("name")] = "".join(e.itertext()).replace("\\'", "'").replace('\\"', '"')
    return out


def demo_label(flavor, q):
    """데모 앱 이름 (민트 채팅은 한국어 이름이 따로 있다)"""
    base = ROOT / "tools/demo-apps/app/src" / flavor / "res"
    for d in ([f"values-{q}"] if q else []) + ["values"]:
        f = base / d / "strings.xml"
        if f.exists():
            for e in ET.parse(f).getroot():
                if e.get("name") == "app_name":
                    return e.text
    raise SystemExit(f"no app_name for demo {flavor}")


def nodes(serial):
    sh(serial, "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = sh(serial, "shell", "cat", "/sdcard/ui.xml").stdout
    res = []
    for m in re.finditer(r"<node [^>]*?>", xml):
        n = m.group(0)
        t = re.search(r' text="([^"]*)"', n)
        d = re.search(r' content-desc="([^"]*)"', n)
        b = re.search(r' bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        if b:
            x1, y1, x2, y2 = map(int, b.groups())
            for v in (t, d):
                if v and v.group(1):
                    res.append((html.unescape(v.group(1)), (x1 + x2) // 2, (y1 + y2) // 2))
    return res


def tap(serial, label, idx=0, wait=2.0, tries=6):
    for _ in range(tries):
        hits = [(x, y) for t, x, y in nodes(serial) if t == label]
        if len(hits) > idx:
            sh(serial, "shell", "input", "tap", str(hits[idx][0]), str(hits[idx][1]))
            time.sleep(wait)
            return
        time.sleep(1.5)
    raise SystemExit(f"not found on screen: {label!r}")


def wait_text(serial, label, timeout=25):
    end = time.time() + timeout
    while time.time() < end:
        if any(t == label for t, _, _ in nodes(serial)):
            return
        time.sleep(1.5)
    raise SystemExit(f"timeout waiting for {label!r}")


def shot(serial, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "wb") as f:
        subprocess.run(["adb", "-s", serial, "exec-out", "screencap", "-p"], stdout=f, check=True)
    print("  saved", path.relative_to(ROOT))


def demo_bar(serial):
    """상태 표시줄을 깔끔하게 (9:00, 배터리 가득, 알림 아이콘 없음)"""
    sh(serial, "shell", "settings", "put", "global", "sysui_demo_allowed", "1")
    for extra in (["-e", "command", "enter"],
                  ["-e", "command", "clock", "-e", "hhmm", "0900"],
                  ["-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false"],
                  ["-e", "command", "network", "-e", "mobile", "show", "-e", "level", "4", "-e", "datatype", "5g"],
                  ["-e", "command", "network", "-e", "wifi", "hide"],
                  ["-e", "command", "notifications", "-e", "visible", "false"]):
        sh(serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", *extra)


DEMO_FLAVOR = {"kr.yeoreogae.demo.memo": "memo", "kr.yeoreogae.demo.chat": "chat", "kr.yeoreogae.demo.todo": "todo"}


def rename_spaces(serial, work, personal, q=None):
    """공간 이름(업무·개인)과 홈에 보이는 앱 이름(만들 때 저장된 것)을 그 언어로"""
    raw = sh(serial, "shell", "run-as", PERSONAL, "cat", "files/spaces.json", check=True).stdout
    spaces = json.loads(raw)
    # '방금 사용' 으로 보이게 (최근 순서는 그대로)
    now = int(time.time() * 1000)
    used = sorted((s for s in spaces if s.get("lastUsedAt")), key=lambda s: -s["lastUsedAt"])
    for rank, s in enumerate(used):
        s["lastUsedAt"] = now - (rank + 1) * 1000
    for s in spaces:
        if s["packageName"] in DEMO_FLAVOR:
            s["appLabel"] = demo_label(DEMO_FLAVOR[s["packageName"]], q)
        if s.get("number") == 1 and s["packageName"] != "kr.yeoreogae.demo.todo":
            s["customName"] = work
        elif s.get("number") == 2:
            s["customName"] = personal
    data = json.dumps(spaces, ensure_ascii=False, separators=(",", ":"))
    subprocess.run(["adb", "-s", serial, "exec-in", "run-as", PERSONAL, "sh", "-c", "cat > files/spaces.json"],
                   input=data.encode("utf-8"), check=True)


IMES = ["com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME",
        "com.google.android.tts/com.google.android.apps.speech.tts.googletts.settings.asr.voiceime.VoiceInputMethodService"]


def type_raw(serial, text):
    """글자를 그대로 넣는다. Gboard 는 앱 언어에 맞춰 자판을 바꿔(한국어 자모·일본어 가나로 변환) 쓸 수 없으므로
    잠깐 음성 입력기로 바꿔 넣고(키 입력을 그대로 칸에 넘김), BACK 으로 음성 입력 창을 닫은 뒤 되돌린다.
    (예전엔 입력기를 모두 껐는데, 2026-12-15 emulator-5554 에서는 그러면 글자가 거의 안 들어갔다)"""
    restore_ime(serial)
    sh(serial, "shell", "ime", "set", IMES[1])
    time.sleep(1)
    try:
        sh(serial, "shell", "input", "text", text)
        time.sleep(1)
        sh(serial, "shell", "input", "keyevent", "BACK")
        time.sleep(1)
    finally:
        restore_ime(serial)


def restore_ime(serial):
    for ime in IMES:
        sh(serial, "shell", "ime", "enable", ime)
    sh(serial, "shell", "ime", "set", IMES[0])


def launch(serial, pkg, locale, night=False):
    sh(serial, "shell", "am", "force-stop", pkg)
    sh(serial, "shell", "cmd", "locale", "set-app-locales", pkg, "--locales", locale)
    sh(serial, "shell", "cmd", "uimode", "night", "yes" if night else "no")
    time.sleep(1)
    sh(serial, "shell", "am", "start", "-n", f"{pkg}/{MAIN}")


def capture(serial, play_lang, tablet=False):
    locale, q = LOCALES[play_lang]
    s = strings(q)
    out = ROOT / "store/screenshots" / (f"raw-tablet-{play_lang}" if tablet else f"raw-{play_lang}")
    print(play_lang, locale)
    work, personal = s["add_preset_work"], s["add_preset_personal"]
    sh(serial, "shell", "am", "force-stop", PERSONAL)
    rename_spaces(serial, work, personal, q)

    # 1) 홈
    launch(serial, PERSONAL, locale)
    wait_text(serial, s["home_my_spaces"])
    time.sleep(1.5)
    shot(serial, out / "home.png")

    # 2) 공간 메뉴 (민트 메모의 첫 공간 = 첫 'Work' 항목 ⋯, 언어마다 화면 안에 보이는 것)
    tap(serial, s["home_space_menu"].replace("%1$s", work), idx=0)
    time.sleep(2.5)  # 시트가 다 올라온 뒤에 찍는다
    shot(serial, out / "sheet.png")
    sh(serial, "shell", "input", "keyevent", "BACK")
    time.sleep(1.5)

    # 3) 새 공간 → 민트 채팅 시트
    tap(serial, s["home_new_space"], wait=3)
    if tablet:
        # 태블릿은 시트 뒤 앱 목록이 다 보여 에뮬레이터에 깔린 다른 회사 앱 이름·아이콘이 찍힌다 →
        # 패키지 이름으로 걸러 시연 앱만 남긴다 (FGS 시험 앱은 main() 에서 잠깐 꺼 둠)
        # 입력이 가끔 안 들어가(2026-12-15 emulator-5554 에서 14개 중 12개) 다른 회사 앱이 그대로 찍혔다 → 들어갔는지 보고 다시
        for attempt in range(4):
            sh(serial, "shell", "uiautomator", "dump", "/sdcard/ui.xml")
            xml = sh(serial, "shell", "cat", "/sdcard/ui.xml").stdout
            if 'text="yeoreogae.demo"' in xml:
                break
            m = re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
            if not m:
                raise SystemExit("search field not found")
            x1, y1, x2, y2 = map(int, m.groups())
            sh(serial, "shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(1.5)
            type_raw(serial, "yeoreogae.demo")
            time.sleep(1.5)
        else:
            raise SystemExit("search text did not go in")
        if any(t == "KakaoTalk" for t, _, _ in nodes(serial)):
            raise SystemExit("other apps still listed")
    tap(serial, demo_label("chat", q), wait=2.5)
    shot(serial, out / "create.png")

    # 4) 어두운 홈
    launch(serial, PERSONAL, locale, night=True)
    wait_text(serial, s["home_my_spaces"])
    time.sleep(1.5)
    shot(serial, out / "home_dark.png")
    sh(serial, "shell", "cmd", "uimode", "night", "no")

    # 5) 환영 화면 (Play 판: 광고 안내가 들어간 문구)
    for attempt in range(3):  # 데이터를 지운 직후 첫 실행이 가끔 화면에 안 뜬다
        sh(serial, "shell", "pm", "clear", PLAY)
        launch(serial, PLAY, locale)
        try:
            wait_text(serial, s["welcome_agree_start"], timeout=30)
            break
        except SystemExit:
            if attempt == 2:
                raise
            print("  welcome not shown, retry")
    time.sleep(1.5)
    shot(serial, out / "welcome.png")
    sh(serial, "shell", "am", "force-stop", PLAY)


def main():
    args = sys.argv[1:]
    tablet = "--tablet" in args
    args = [a for a in args if a != "--tablet"]
    serial, langs = args[0], args[1:]
    if not langs:
        print(__doc__)
        sys.exit(2)
    if tablet:
        sh(serial, "shell", "pm", "disable-user", "--user", "0", "kr.yeoreogae.demo.fgs")
        sh(serial, "shell", "wm", "size", "1600x2560")
        sh(serial, "shell", "wm", "density", "320")
        time.sleep(2)
    demo_bar(serial)
    try:
        for lang in langs:
            capture(serial, lang, tablet)
    finally:
        if tablet:
            restore_ime(serial)
            sh(serial, "shell", "pm", "enable", "kr.yeoreogae.demo.fgs")
            sh(serial, "shell", "wm", "size", "reset")
            sh(serial, "shell", "wm", "density", "reset")
        # 원래대로: 영어 이름·영어
        en = strings(None)
        sh(serial, "shell", "am", "force-stop", PERSONAL)
        rename_spaces(serial, en["add_preset_work"], en["add_preset_personal"])
        sh(serial, "shell", "cmd", "uimode", "night", "no")
        sh(serial, "shell", "cmd", "locale", "set-app-locales", PERSONAL, "--locales", "en-US")
        sh(serial, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "exit")


if __name__ == "__main__":
    main()
