"""Play Console 스토어 등록정보의 그래픽(앱 아이콘·그래픽 이미지·휴대전화 스크린샷)만 새 파일로 바꾸는 Playwright 코드.
사용: python3 -I tools/store/console/make_asset_scripts.py  → tools/store/console/assets_<코드>.js
기본 스토어 등록정보 화면에서 browser_run_code 로 실행: (번역이면 언어 고르기) → 그룹마다 붙은 애셋 떼기 →
애셋 라이브러리에서 새 파일 올리기(올리면 그 그룹에 붙음) → 임시 저장. 글(이름·설명)은 건드리지 않는다.
올릴 파일은 tools/screenshots/upload/<언어>_<장>_144.png (1.4.4 때 새로 만든 화면, 옛 파일과 이름이 겹치지 않게)."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
UP = ROOT / "tools/screenshots/upload"
TAG = "144"
SHOTS = ["01_home", "02_create", "03_sheet", "04_home_dark", "05_welcome"]
# (콘솔 메뉴 이름 또는 None=기본 언어, 파일 코드, 스크린샷 폴더 코드, 아이콘, 그래픽 이미지)
LANGS = [
    (None, "en-US", "en", f"app_icon_512_{TAG}.png", f"feature_graphic_{TAG}_en.png"),
    ("한국어 – ko-KR", "ko-KR", "ko", None, f"feature_graphic_{TAG}_ko.png"),
    ("일본어 – ja-JP", "ja-JP", "ja-JP", None, None), ("중국어(번체) – zh-TW", "zh-TW", "zh-TW", None, None),
    ("중국어(홍콩) – zh-HK", "zh-HK", "zh-TW", None, None),
    ("스페인어(라틴 아메리카) – es-419", "es-419", "es-419", None, None),
    ("스페인어(스페인) – es-ES", "es-ES", "es-419", None, None), ("스페인어(미국) – es-US", "es-US", "es-419", None, None),
    ("포르투갈어(브라질) – pt-BR", "pt-BR", "pt-BR", None, None), ("독일어 – de-DE", "de-DE", "de-DE", None, None),
    ("프랑스어(프랑스) – fr-FR", "fr-FR", "fr-FR", None, None), ("이탈리아어 – it-IT", "it-IT", "it-IT", None, None),
    ("러시아어 – ru-RU", "ru-RU", "ru-RU", None, None), ("인도네시아어 – id", "id", "id", None, None),
    ("베트남어 – vi", "vi", "vi", None, None), ("태국어 – th", "th", "th", None, None),
    ("튀르키예어 – tr-TR", "tr-TR", "tr-TR", None, None),
]

TEMPLATE = r"""async (page) => {
  const L = %(cfg)s;
  const log = [];
  if (L.menu) {
    await page.getByRole('button', { name: / – [a-zA-Z]{2,3}(-[A-Z0-9]+)?$/ }).first().click();
    await page.waitForTimeout(800);
    await page.getByRole('menuitemradio', { name: new RegExp(L.menu.replace(/[()]/g, '\\$&')) }).click();
    await page.waitForTimeout(3500);
  }
  const group = (title) => page.getByText(title, { exact: true }).first().locator('xpath=ancestor::*[@role="group"][1]');
  const attached = (g) => g.evaluate(el => [...el.querySelectorAll('*')].filter(e => e.children.length === 0 && /\.(png|jpe?g)$/i.test(e.textContent.trim())).map(e => e.textContent.trim()));
  async function replace(title, files, onlyIfAttached) {
    const g = group(title);
    // 번역의 아이콘·그래픽 이미지: 따로 붙은 게 없으면 기본 언어 것을 쓰므로 그대로 둔다
    if (onlyIfAttached && (await attached(g)).length === 0) { log.push(title + ': (기본 언어 것)'); return; }
    for (let i = 0; i < 12; i++) {   // 붙은 것 떼기 (지우면 목록이 바뀌어 매번 첫 번째를 다시 찾음)
      const del = g.getByRole('button', { name: /\.(png|jpe?g) 삭제$/i });
      if (await del.count() === 0) break;
      await del.first().click(); await page.waitForTimeout(600);
    }
    await g.getByRole('button', { name: '애셋 라이브러리 열기' }).click();
    await page.waitForTimeout(2000);
    for (const f of files) {   // 업로드 버튼 대신 파일 입력란에 바로 (버튼은 MCP 에 파일 선택 창을 쌓음)
      await page.locator('input[type=file]').last().setInputFiles(f);
      await page.waitForTimeout(5500);
    }
    await page.getByRole('button', { name: '측면 패널 닫기' }).click();
    await page.waitForTimeout(1000);
    log.push(title + ': ' + (await attached(g)).join(','));
  }
  await replace('앱 아이콘', [L.icon], !L.menu ? false : true);
  await replace('그래픽 이미지', [L.feature], !L.menu ? false : L.featureOnlyIfAttached);
  await replace('휴대전화 스크린샷', L.shots);
  await page.getByRole('button', { name: '임시보관함에 저장' }).click();
  await page.waitForTimeout(5000);
  const msg = await page.evaluate(() => (document.body.innerText.match(/[^\n]*(저장됨|저장되었|저장할 수 없|오류)[^\n]*/g) || []).slice(0, 4));
  log.push('save: ' + msg.join(' / '));
  return (L.menu || 'default') + ' | ' + log.join(' | ');
}
"""

for menu, code, shots, icon, feature in LANGS:
    files = [UP / f"{shots}_{s}_{TAG}.png" for s in SHOTS]
    extra = [UP / x for x in (icon, feature) if x]
    for f in files + extra:
        assert f.exists(), f
    # 아이콘은 모든 언어에 같은 새 파일, 그래픽 이미지는 한국어만 한국어판(따로 정한 것), 나머지는 붙어 있을 때만 영어판
    cfg = {"menu": menu, "shots": [str(f) for f in files], "icon": str(UP / f"app_icon_512_{TAG}.png"),
           "feature": str(UP / (feature or f"feature_graphic_{TAG}_en.png")), "featureOnlyIfAttached": feature is None}
    (ROOT / f"tools/store/console/assets_{code}.js").write_text(TEMPLATE % {"cfg": json.dumps(cfg, ensure_ascii=False)}, encoding="utf-8")
print("ok", len(LANGS))
