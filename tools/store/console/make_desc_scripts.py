"""Play Console 스토어 등록정보의 '자세한 설명'만 저장소 최신 문구로 바꾸는 Playwright 코드 (2026-12-11, 1.4.5).
사용: python3 -I tools/store/console/make_desc_scripts.py → tools/store/console/desc_all.js 하나
기본 스토어 등록정보 편집 화면에서 browser_run_code 로 실행: 언어마다 고르기 → 자세한 설명 채우기 → 임시 저장.
문구: en-US·ko-KR 은 store/listing.md 의 ```text 블록(■ 4개), 나머지는 store/i18n/<코드>.json 의 full.
zh-HK 는 zh-TW, es-ES·es-US 는 es-419 문구."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]


def listing_full():
    s = (ROOT / "store/listing.md").read_text(encoding="utf-8")
    blocks = s.split("```")
    out = {}
    for i in range(1, len(blocks), 2):
        b = blocks[i]
        if b.count("■") == 4:
            body = b[len("text\n"):] if b.startswith("text\n") else b
            out["ko" if "공간" in body else "en"] = body.strip("\n")
    assert set(out) == {"ko", "en"}, out.keys()
    return out


L = listing_full()
i18n = lambda c: json.loads((ROOT / f"store/i18n/{c}.json").read_text(encoding="utf-8"))["full"]
LANGS = [  # (콘솔 메뉴 이름 또는 None=기본 언어, 문구)
    (None, L["en"]), ("한국어 – ko-KR", L["ko"]),
    ("일본어 – ja-JP", i18n("ja-JP")), ("중국어(번체) – zh-TW", i18n("zh-TW")), ("중국어(홍콩) – zh-HK", i18n("zh-TW")),
    ("스페인어(라틴 아메리카) – es-419", i18n("es-419")), ("스페인어(스페인) – es-ES", i18n("es-419")),
    ("스페인어(미국) – es-US", i18n("es-419")), ("포르투갈어(브라질) – pt-BR", i18n("pt-BR")),
    ("독일어 – de-DE", i18n("de-DE")), ("프랑스어(프랑스) – fr-FR", i18n("fr-FR")), ("이탈리아어 – it-IT", i18n("it-IT")),
    ("러시아어 – ru-RU", i18n("ru-RU")), ("인도네시아어 – id", i18n("id")), ("베트남어 – vi", i18n("vi")),
    ("태국어 – th", i18n("th")), ("튀르키예어 – tr-TR", i18n("tr-TR")),
]
for m, t in LANGS:
    assert len(t) <= 4000, m

TEMPLATE = r"""async (page) => {
  const LANGS = %(langs)s;
  const out = [];
  for (const [menu, full] of LANGS) {
    if (menu) {
      await page.getByRole('button', { name: / – [a-zA-Z]{2,3}(-[A-Z0-9]+)?$/ }).first().click();
      await page.waitForTimeout(800);
      await page.getByRole('menuitemradio', { name: new RegExp(menu.replace(/[()]/g, '\\$&')) }).first().click();
      await page.waitForTimeout(3000);
    }
    const box = page.getByRole('textbox', { name: '자세한 설명' });
    const before = await box.inputValue();
    if (before === full) { out.push((menu || 'en-US') + ': same'); continue; }
    await box.fill(full);
    await page.waitForTimeout(600);
    // 설문 팝업이 저장 버튼을 가리면 치운다
    await page.evaluate(() => document.querySelectorAll('[id*=survey], .hats-survey, iframe[src*=survey]').forEach(e => e.remove()));
    await page.getByRole('button', { name: '임시보관함에 저장' }).click();
    await page.waitForTimeout(4500);
    const after = await box.inputValue();
    const msg = await page.evaluate(() => (document.body.innerText.match(/[^\n]*(저장되었|저장할 수 없|오류)[^\n]*/g) || []).slice(0, 1).join(''));
    out.push((menu || 'en-US') + ': ' + before.length + '→' + after.length + (after === full ? ' ok' : ' MISMATCH') + ' | ' + msg);
  }
  return out.join('\n');
}
"""
(ROOT / "tools/store/console/desc_all.js").write_text(
    TEMPLATE % {"langs": json.dumps(LANGS, ensure_ascii=False)}, encoding="utf-8")
print("ok", len(LANGS))
