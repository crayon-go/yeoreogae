"""Play Console 스토어 등록정보의 태블릿 스크린샷(7인치·10인치)을 올리는 Playwright 코드 (언어마다 한 파일).
사용: python3 -I tools/store/console/make_tablet_scripts.py  → tools/store/console/tablet_<코드>.js
준비: store/screenshots/tablet/<폴더>/01~05 (capture_raw.py --tablet → make_screenshots.py ... tablet).
      이 스크립트가 tools/screenshots/upload/<폴더>_<장>_tab144.png 로 복사한다 (옛 파일과 이름이 안 겹치게).
기본 스토어 등록정보 편집 화면에서 browser_run_code 로 실행: (번역이면 언어 고르기) → '태블릿 애셋' 펼치기 →
7인치·10인치 칸마다 붙은 것 떼고 5장 올리기 → 임시 저장. 같은 1440x2560 그림을 두 칸에 쓴다."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
UP = ROOT / "tools/screenshots/upload"
TAG = "tab144"
SHOTS = ["01_home", "02_create", "03_sheet", "04_home_dark", "05_welcome"]
# (콘솔 메뉴 이름 또는 None=기본 언어, 파일 코드, store/screenshots/tablet/ 아래 폴더)
LANGS = [
    (None, "en-US", "en"), ("한국어 – ko-KR", "ko-KR", "ko"),
    ("일본어 – ja-JP", "ja-JP", "ja-JP"), ("중국어(번체) – zh-TW", "zh-TW", "zh-TW"), ("중국어(홍콩) – zh-HK", "zh-HK", "zh-TW"),
    ("스페인어(라틴 아메리카) – es-419", "es-419", "es-419"), ("스페인어(스페인) – es-ES", "es-ES", "es-419"),
    ("스페인어(미국) – es-US", "es-US", "es-419"), ("포르투갈어(브라질) – pt-BR", "pt-BR", "pt-BR"),
    ("독일어 – de-DE", "de-DE", "de-DE"), ("프랑스어(프랑스) – fr-FR", "fr-FR", "fr-FR"), ("이탈리아어 – it-IT", "it-IT", "it-IT"),
    ("러시아어 – ru-RU", "ru-RU", "ru-RU"), ("인도네시아어 – id", "id", "id"), ("베트남어 – vi", "vi", "vi"),
    ("태국어 – th", "th", "th"), ("튀르키예어 – tr-TR", "tr-TR", "tr-TR"),
]

TEMPLATE = r"""async (page) => {
  const L = %(cfg)s;
  const log = [];
  // 가끔 뜨는 Google 설문 창이 버튼 클릭을 가로막는다
  const noSurvey = () => page.evaluate(() => document.querySelectorAll('#google-hats-survey').forEach(e => e.remove()));
  await noSurvey();
  if (L.menu) {
    await page.getByRole('button', { name: / – [a-zA-Z]{2,3}(-[A-Z0-9]+)?$/ }).first().click();
    await page.waitForTimeout(800);
    await page.getByRole('menuitemradio', { name: new RegExp(L.menu.replace(/[()]/g, '\\$&')) }).click();
    await page.waitForTimeout(3500);
  }
  // '태블릿 애셋' 이 접혀 있으면 펼친다
  if (!(await page.getByText('7인치 태블릿 스크린샷', { exact: true }).first().isVisible().catch(() => false))) {
    await page.getByRole('button', { name: /태블릿 애셋/ }).first().click();   // 글자를 눌러선 안 펼쳐짐
    await page.waitForTimeout(1500);
  }
  const group = (title) => page.getByText(title, { exact: true }).first().locator('xpath=ancestor::*[@role="group"][1]');
  const attached = (g) => g.evaluate(el => [...el.querySelectorAll('*')].filter(e => e.children.length === 0 && /\.(png|jpe?g)$/i.test(e.textContent.trim())).map(e => e.textContent.trim()));
  async function replace(title, files) {
    const g = group(title);
    for (let i = 0; i < 12; i++) {   // 붙은 것 떼기
      const del = g.getByRole('button', { name: /\.(png|jpe?g) 삭제$/i });
      if (await del.count() === 0) break;
      await del.first().click(); await page.waitForTimeout(600);
    }
    await g.getByRole('button', { name: '애셋 라이브러리 열기' }).click();
    await page.waitForTimeout(2000);
    for (const f of files) {   // 업로드 버튼 대신 파일 입력란에 바로 (올리면 연 칸에 붙음)
      await page.locator('input[type=file]').last().setInputFiles(f);
      await page.waitForTimeout(5500);
    }
    await page.getByRole('button', { name: '측면 패널 닫기' }).click();
    await page.waitForTimeout(1000);
    log.push(title + ': ' + (await attached(g)).join(','));
  }
  await replace('7인치 태블릿 스크린샷', L.shots);
  await replace('10인치 태블릿 스크린샷', L.shots);
  await noSurvey();
  await page.getByRole('button', { name: '임시보관함에 저장' }).click();
  await page.waitForTimeout(5000);
  const msg = await page.evaluate(() => (document.body.innerText.match(/[^\n]*(저장됨|저장되었|저장할 수 없|오류)[^\n]*/g) || []).slice(0, 4));
  log.push('save: ' + msg.join(' / '));
  return (L.menu || 'default') + ' | ' + log.join(' | ');
}
"""

for menu, code, folder in LANGS:
    files = []
    for s in SHOTS:
        src = ROOT / "store/screenshots/tablet" / folder / f"{s}.png"
        assert src.exists(), src
        dst = UP / f"{folder}_{s}_{TAG}.png"
        shutil.copy2(src, dst)
        files.append(str(dst))
    cfg = {"menu": menu, "shots": files}
    (ROOT / f"tools/store/console/tablet_{code}.js").write_text(TEMPLATE % {"cfg": json.dumps(cfg, ensure_ascii=False)}, encoding="utf-8")
print("ok", len(LANGS))
