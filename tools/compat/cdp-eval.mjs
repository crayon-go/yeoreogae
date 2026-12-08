// usage: node tools/compat/cdp-eval.mjs <ws-url> "<js expression>"
// 디버그 빌드 WebView 에 JS 를 한 번 실행한다 (adb forward tcp:9333 localabstract:webview_devtools_remote_<pid>)
const [ws, expr] = process.argv.slice(2);
const sock = new WebSocket(ws);
sock.onopen = () => sock.send(JSON.stringify({ id: 1, method: 'Runtime.evaluate', params: { expression: expr, returnByValue: true } }));
sock.onmessage = (m) => { const d = JSON.parse(m.data); if (d.id === 1) { console.log(JSON.stringify(d.result?.result?.value ?? d.result)); sock.close(); } };
sock.onerror = (e) => { console.error('ws error', e.message); process.exit(1); };
