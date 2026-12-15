"""포그라운드 서비스 권한 신고용 동영상을 에뮬레이터에서 찍는다 (Play Console → 앱 콘텐츠 → 포그라운드 서비스 권한).

사용: python3 -I tools/store/record_fgs_video.py <serial>
      python3 -I tools/store/record_fgs_video.py --render   (찍어 둔 raw.mp4·marks.json 으로 설명 띠만 다시)
준비:
- Play 판 debug(com.mintchoco.yeoreogae)에 관리자 코드를 넣어 광고를 끄고, 공간 'Mint Music 1'·'Mint Drive 1' 만 둔다
  (tools/demo-apps 의 music·drive 판: 실제로 소리를 내는 재생, 실제로 파일을 쓰는 백업. 다른 회사 앱 이름이 안 나오게)
- 알림창에 개인 정보가 있는 알림이 없게 (이 스크립트가 시작할 때 '모두 지우기'를 누른다)
결과: store/fgs_video/fgs_demo.mp4 (위에 영어 설명 띠를 붙인 것), raw.mp4 (원본)
"""
import json
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from capture_raw import demo_bar, nodes, sh, tap, wait_text  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "store/fgs_video"
PLAY, MAIN = "com.mintchoco.yeoreogae", "kr.yeoreogae.ui.MainActivity"
FONT = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"
BAND = 300


def clear_shade(s):
    sh(s, "shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(2.5)
    for t, x, y in nodes(s):
        if t == "Clear all":
            sh(s, "shell", "input", "tap", str(x), str(y))
            time.sleep(1.5)
            break
    sh(s, "shell", "cmd", "statusbar", "collapse")
    time.sleep(1.5)


def main():
    if sys.argv[1] == "--render":
        render()
        return
    s = sys.argv[1]
    OUT.mkdir(parents=True, exist_ok=True)
    sh(s, "shell", "cmd", "locale", "set-app-locales", PLAY, "--locales", "en-US")
    sh(s, "shell", "am", "force-stop", PLAY)
    demo_bar(s)
    clear_shade(s)
    sh(s, "shell", "input", "keyevent", "HOME")
    time.sleep(1.5)

    rec = subprocess.Popen(["adb", "-s", s, "shell", "screenrecord", "--bit-rate", "8000000", "--time-limit", "180",
                            "/sdcard/fgs_raw.mp4"])
    t0 = time.time()
    marks = []

    def mark(text):
        marks.append((time.time() - t0, text))
        print(f"  {time.time() - t0:5.1f}s  {text}")

    time.sleep(1.0)
    mark("Multi Apps runs your apps in separate spaces")
    sh(s, "shell", "am", "start", "-n", f"{PLAY}/{MAIN}")
    wait_text(s, "Mint Music 1")
    time.sleep(2.5)
    mark("1. Open a music app in a space and start playback")
    tap(s, "Mint Music 1", wait=0)
    wait_text(s, "PLAY")
    time.sleep(1.5)
    tap(s, "PLAY", wait=5)
    mark("2. Leave the app: playback keeps going (media playback FGS)")
    sh(s, "shell", "input", "keyevent", "HOME")
    time.sleep(5)
    mark("An ongoing notification shows while it plays")
    sh(s, "shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(7)
    mark("3. Pause from the notification: the service stops at once")
    tap(s, "Pause", wait=4)
    sh(s, "shell", "cmd", "statusbar", "collapse")
    time.sleep(2)

    mark("4. Start a user-initiated photo backup in another space")
    sh(s, "shell", "am", "start", "-n", f"{PLAY}/{MAIN}")
    wait_text(s, "Mint Drive 1")
    time.sleep(2)
    tap(s, "Mint Drive 1", wait=0)
    wait_text(s, "BACK UP NOW")
    time.sleep(1.5)
    tap(s, "BACK UP NOW", wait=4)
    mark("5. Leave the app: the upload continues (data sync FGS)")
    sh(s, "shell", "input", "keyevent", "HOME")
    time.sleep(5)
    mark("A progress notification shows during the transfer")
    sh(s, "shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(8)
    sh(s, "shell", "cmd", "statusbar", "collapse")
    # 끝날 때까지 (약 60초)
    end = time.time() + 90
    while time.time() < end:
        out = sh(s, "shell", "dumpsys", "notification", "--noredact").stdout
        if "Backup complete" in out:
            break
        time.sleep(2)
    sh(s, "shell", "cmd", "statusbar", "expand-notifications")
    time.sleep(1)
    mark("6. When the transfer ends, the foreground service stops")
    time.sleep(6)
    sh(s, "shell", "cmd", "statusbar", "collapse")
    time.sleep(1.5)
    mark("")
    time.sleep(0.5)

    sh(s, "shell", "pkill", "-INT", "screenrecord")
    t_stop = time.time() - t0
    rec.wait(timeout=30)
    time.sleep(2)
    raw = OUT / "raw.mp4"
    subprocess.run(["adb", "-s", s, "pull", "/sdcard/fgs_raw.mp4", str(raw)], check=True, capture_output=True)
    sh(s, "shell", "rm", "/sdcard/fgs_raw.mp4")
    sh(s, "shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "exit")
    # 녹화는 adb 가 뜨는 만큼 늦게 시작한다: 멈춘 시각 - 동영상 길이 만큼 앞당긴다
    dur = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(raw)],
                               capture_output=True, text=True).stdout)
    offset = max(0.0, t_stop - dur)
    (OUT / "marks.json").write_text(json.dumps([(round(t - offset, 2), x) for t, x in marks], ensure_ascii=False, indent=1))
    render()


def render():
    raw = OUT / "raw.mp4"
    marks = json.loads((OUT / "marks.json").read_text())
    # 위에 설명 띠: 각 구간에 그 문구. screenrecord 는 화면이 바뀔 때만 프레임을 내므로 먼저 30fps 로 고르게 만든다
    filters = ["fps=30", f"pad=iw:ih+{BAND}:0:{BAND}:color=0x1C1830"]
    for i, (t, text) in enumerate(marks):
        if not text:
            continue
        t_end = marks[i + 1][0] if i + 1 < len(marks) else t + 10
        # 두 줄까지 단어 단위로 나눠 파일로 넘긴다 (특수 문자 이스케이프 걱정 없음)
        lines, cur = [], ""
        for w in text.split(" "):
            if len(cur) + len(w) + 1 > 36 and cur:
                lines.append(cur); cur = w
            else:
                cur = (cur + " " + w).strip()
        lines.append(cur)
        tf = OUT / f"caption_{i}.txt"
        tf.write_text("\n".join(lines))
        filters.append(f"drawtext=fontfile='{FONT}':textfile='{tf}':fontcolor=white:fontsize=48:line_spacing=14:"
                       f"x=(w-text_w)/2:y=({BAND}-text_h)/2:enable='between(t,{t:.2f},{t_end:.2f})'")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(raw), "-vf", ",".join(filters),
                    "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "20", "-an", str(OUT / "fgs_demo.mp4")], check=True)
    print("ok", (OUT / "fgs_demo.mp4").relative_to(ROOT))


main()
