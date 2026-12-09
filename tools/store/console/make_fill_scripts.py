"""Play Console 스토어 등록정보 번역 채우기용 Playwright 코드(언어마다 한 파일)를 만든다.
사용: python3 -I tools/store/console/make_fill_scripts.py  → tools/store/console/fill_<console 코드>.js
각 파일은 playwright browser_run_code 로 실행: 언어 고르기 → 이름·설명 입력 → 스크린샷 5장 순서대로 올리기 → 임시 저장."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
UP = ROOT / "tools/screenshots/upload"
# Console 메뉴 이름, 문구(json), 스크린샷 폴더
LANGS = [
    ("일본어 – ja-JP", "ja-JP", "ja-JP"), ("중국어(번체) – zh-TW", "zh-TW", "zh-TW"), ("중국어(홍콩) – zh-HK", "zh-TW", "zh-TW"),
    ("스페인어(라틴 아메리카) – es-419", "es-419", "es-419"), ("스페인어(스페인) – es-ES", "es-419", "es-419"),
    ("스페인어(미국) – es-US", "es-419", "es-419"), ("포르투갈어(브라질) – pt-BR", "pt-BR", "pt-BR"),
    ("독일어 – de-DE", "de-DE", "de-DE"), ("프랑스어(프랑스) – fr-FR", "fr-FR", "fr-FR"), ("이탈리아어 – it-IT", "it-IT", "it-IT"),
    ("러시아어 – ru-RU", "ru-RU", "ru-RU"), ("인도네시아어 – id", "id", "id"), ("베트남어 – vi", "vi", "vi"),
    ("태국어 – th", "th", "th"), ("튀르키예어 – tr-TR", "tr-TR", "tr-TR"),
]
SHOTS = ["01_home", "02_create", "03_sheet", "04_home_dark", "05_welcome"]

TEMPLATE = r"""async (page) => {
  const L = %(cfg)s;
  const log = [];
  // 1) 언어 고르기
  await page.getByRole('button', { name: / – [a-zA-Z]{2,3}(-[A-Z0-9]+)?$/ }).first().click();
  await page.waitForTimeout(800);
  await page.getByRole('menuitemradio', { name: new RegExp(L.menu.replace(/[()]/g, '\\$&')) }).click();
  await page.waitForTimeout(3000);
  // 2) 글
  await page.getByRole('textbox', { name: '앱 이름' }).fill(L.title);
  await page.getByRole('textbox', { name: '간단한 설명' }).fill(L.short);
  await page.getByRole('textbox', { name: '자세한 설명' }).fill(L.full);
  await page.waitForTimeout(800);
  // 3) 휴대전화 스크린샷: 이미 붙은 것이 있으면 떼고, 순서대로 한 장씩 올린다 (올리면 자동으로 붙음)
  // 하나 지우면 목록 순서가 바뀌므로 매번 첫 번째 것을 다시 찾는다
  for (let i = 0; i < 10; i++) {
    const del = page.getByRole('button', { name: new RegExp('^' + L.prefix + '.*\\.png 삭제$') });
    if (await del.count() === 0) break;
    await del.first().click(); await page.waitForTimeout(600);
  }
  const phone = page.getByText('휴대전화 스크린샷', { exact: true }).first().locator('xpath=ancestor::*[@role="group"][1]');
  await phone.getByRole('button', { name: '애셋 라이브러리 열기' }).click();
  await page.waitForTimeout(2000);
  for (const f of L.files) {
    // 업로드 버튼 대신 파일 입력란에 바로 넣는다 (버튼을 누르면 MCP 에 파일 선택 창이 쌓임)
    await page.locator('input[type=file]').last().setInputFiles(f);
    await page.waitForTimeout(5500);
  }
  await page.getByRole('button', { name: '측면 패널 닫기' }).click();
  await page.waitForTimeout(1000);
  const names = await phone.evaluate(el => [...el.querySelectorAll('*')].filter(e => e.children.length === 0 && /\.png$/.test(e.textContent.trim())).map(e => e.textContent.trim()));
  log.push('shots: ' + names.join(','));
  // 4) 임시 저장
  await page.getByRole('button', { name: '임시보관함에 저장' }).click();
  await page.waitForTimeout(5000);
  const msg = await page.evaluate(() => (document.body.innerText.match(/[^\n]*(저장됨|저장되었|저장할 수 없|오류)[^\n]*/g) || []).slice(0, 4));
  log.push('save: ' + msg.join(' / '));
  return L.menu + ' | ' + log.join(' | ');
}
"""

for menu, js, shots in LANGS:
    d = json.load(open(ROOT / "store/i18n" / f"{js}.json", encoding="utf-8"))
    assert len(d["title"]) <= 30 and len(d["short"]) <= 80 and len(d["full"]) <= 4000, menu
    cfg = {"menu": menu, "title": d["title"], "short": d["short"], "full": d["full"], "prefix": f"{shots}_",
           "files": [str(UP / f"{shots}_{s}.png") for s in SHOTS]}
    code = menu.split(" – ")[1]
    (ROOT / f"tools/store/console/fill_{code}.js").write_text(TEMPLATE % {"cfg": json.dumps(cfg, ensure_ascii=False)}, encoding="utf-8")
print("ok", len(LANGS))
