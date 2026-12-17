package judge;

/**
 * Pure zero-config DB-PTIT Web UI:
 * - Left: Search & pick from 163 exercises (server starts immediately)
 * - Right: Exercise info + Live 20-case scoreboard (Total / Passed / Failed / Score) + Error details
 * - NO file picker, NO classpath inputs, NO complex forms!
 *   Just press Run ONCE in NetBeans / IntelliJ -> runs all 20 testcases automatically!
 */
final class JudgeWebUiPage {
  private JudgeWebUiPage() {}

  static String html() {
    return HTML;
  }

  private static final String HTML =
      """
<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>PTIT NetworkLab · Local Server</title>
<style>
  :root {
    --bg: #0b1120; --surface: #111827; --surface2: #1e293b; --surface3: #0f172a;
    --border: #263248; --text: #f1f5f9; --muted: #94a3b8;
    --primary: #3b82f6; --primary-hover: #2563eb;
    --ac: #22c55e; --wa: #ef4444; --tle: #eab308; --re: #c084fc; --pe: #f97316; --nc: #38bdf8;
  }
  body.light {
    --bg: #f1f5f9; --surface: #ffffff; --surface2: #f8fafc; --surface3: #f1f5f9;
    --border: #cbd5e1; --text: #0f172a; --muted: #475569;
  }
  * { box-sizing: border-box; }
  html, body { height: 100%; margin: 0; font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif; background: var(--bg); color: var(--text); }
  button, input { font-family: inherit; }

  .topbar {
    height: 54px; display: flex; align-items: center; justify-content: space-between; gap: 12px;
    padding: 0 20px; background: var(--surface); border-bottom: 1px solid var(--border);
    position: sticky; top: 0; z-index: 20;
  }
  .brand { display: flex; align-items: center; gap: 10px; font-weight: 800; font-size: 16px; }
  .logo {
    width: 30px; height: 30px; border-radius: 8px; display: grid; place-items: center;
    background: linear-gradient(135deg, #2563eb, #06b6d4); color: #fff; font-weight: 900; font-size: 13px;
  }
  .sub-tag { font-size: 12px; color: var(--muted); background: var(--surface2); border: 1px solid var(--border); padding: 3px 9px; border-radius: 999px; font-weight: 600; }
  .top-actions { display: flex; align-items: center; gap: 8px; }

  .btn {
    display: inline-flex; align-items: center; justify-content: center; gap: 6px;
    padding: 7px 13px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--text); cursor: pointer; font-size: 13px; font-weight: 600;
  }
  .btn:hover:not(:disabled) { border-color: var(--primary); }
  .btn:disabled { opacity: 0.45; cursor: not-allowed; }
  .btn-danger { background: rgba(239,68,68,0.14); border-color: rgba(239,68,68,0.45); color: #f87171; }
  .btn-danger:hover:not(:disabled) { background: rgba(239,68,68,0.26); }
  .btn-sm { padding: 5px 10px; font-size: 12px; }

  .layout { display: grid; grid-template-columns: 320px 1fr; height: calc(100vh - 54px); overflow: hidden; }
  @media (max-width: 920px) {
    .layout { grid-template-columns: 1fr; height: auto; overflow: visible; }
    .sidebar { max-height: 330px; }
  }

  /* Left Sidebar: Search & 163 Exercises */
  .sidebar { background: var(--surface); border-right: 1px solid var(--border); display: flex; flex-direction: column; overflow: hidden; }
  .sidebar-head { padding: 12px 14px; border-bottom: 1px solid var(--border); display: flex; flex-direction: column; gap: 8px; }
  .search {
    width: 100%; padding: 8px 11px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface3); color: var(--text); font-size: 13px; outline: none;
  }
  .search:focus { border-color: var(--primary); }
  .gtabs { display: flex; gap: 5px; }
  .gtab {
    flex: 1; padding: 5px 4px; border-radius: 7px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--muted); font-size: 11px; font-weight: 700; cursor: pointer; text-align: center;
  }
  .gtab.active { background: var(--primary); color: #fff; border-color: var(--primary); }
  .ex-count { font-size: 12px; color: var(--muted); }
  .ex-list { overflow-y: auto; flex: 1; padding: 8px; display: flex; flex-direction: column; gap: 6px; }
  .ex-item {
    padding: 10px 12px; border-radius: 10px; border: 1px solid transparent;
    background: var(--surface2); cursor: pointer;
  }
  .ex-item:hover { border-color: var(--border); }
  .ex-item.active { border-color: var(--primary); background: rgba(59,130,246,0.14); }
  .ex-top { display: flex; justify-content: space-between; align-items: center; gap: 6px; margin-bottom: 3px; }
  .ex-code { font-family: ui-monospace, Consolas, monospace; font-weight: 800; font-size: 13.5px; }
  .ex-proto { font-size: 11px; padding: 2px 7px; border-radius: 999px; background: var(--surface3); border: 1px solid var(--border); color: var(--muted); font-weight: 600; }
  .ex-task { font-size: 12px; color: var(--muted); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.4; }

  /* Right Main Panel */
  .main { overflow-y: auto; padding: 18px 22px 48px; display: flex; flex-direction: column; gap: 16px; }
  .card { background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 18px 20px; }

  .head-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
  .title-line { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .title-line h2 { margin: 0; font-size: 23px; font-family: ui-monospace, Consolas, monospace; }
  .badge { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 700; padding: 4px 10px; border-radius: 999px; }
  .badge-on { background: rgba(34,197,94,0.16); color: var(--ac); border: 1px solid rgba(34,197,94,0.45); }
  .badge-off { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); }
  .badge-proto { background: rgba(59,130,246,0.15); color: #60a5fa; border: 1px solid rgba(59,130,246,0.35); }
  .badge-ac { background: rgba(34,197,94,0.18); color: var(--ac); border: 1px solid rgba(34,197,94,0.5); }
  .badge-fail { background: rgba(239,68,68,0.18); color: var(--wa); border: 1px solid rgba(239,68,68,0.5); }
  .badge-run { background: rgba(59,130,246,0.18); color: #60a5fa; border: 1px solid rgba(59,130,246,0.5); }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: currentColor; }
  .task-desc { margin: 8px 0 0; font-size: 14px; color: var(--muted); line-height: 1.5; }

  .endpoint-bar {
    margin-top: 12px; padding: 10px 14px; border-radius: 9px; background: var(--surface3);
    border: 1px solid var(--border); display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap;
    font-size: 13px;
  }
  .endpoint-addr { font-family: ui-monospace, Consolas, monospace; font-weight: 700; color: #60a5fa; }
  .port-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .port-input {
    width: 84px; padding: 5px 8px; border-radius: 7px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--text); font-size: 12.5px; font-family: ui-monospace, Consolas, monospace;
  }
  .err-inline { color: var(--wa); font-size: 13px; font-weight: 600; margin-top: 8px; }
  .notice-inline {
    margin-top: 10px; padding: 9px 12px; border-radius: 8px; font-size: 12.5px;
    background: rgba(234,179,8,0.12); border: 1px solid rgba(234,179,8,0.45); color: var(--tle);
  }
  .statement-box {
    margin-top: 12px; background: var(--surface3); border: 1px solid var(--border);
    border-radius: 10px; overflow: hidden;
  }
  .statement-box summary {
    padding: 10px 14px; cursor: pointer; font-size: 13px; font-weight: 700;
    color: var(--text); display: flex; align-items: center; justify-content: space-between; gap: 8px;
    background: var(--surface2); border-bottom: 1px solid var(--border);
  }
  .statement-body {
    padding: 14px 16px; font-size: 13.5px; line-height: 1.65; white-space: pre-wrap;
    word-break: break-word; color: var(--text); max-height: 360px; overflow-y: auto;
  }
  .statement-tip {
    padding: 8px 16px; font-size: 12px; color: #60a5fa;
    background: rgba(59,130,246,0.08); border-top: 1px solid var(--border);
  }

  /* Big Scoreboard */
  .res-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
  .res-head h3 { margin: 0; font-size: 15px; display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .filters { display: flex; gap: 6px; flex-wrap: wrap; }
  .fbtn { padding: 4px 10px; border-radius: 7px; border: 1px solid var(--border); background: var(--surface2); color: var(--muted); font-size: 12px; font-weight: 600; cursor: pointer; }
  .fbtn.active { background: var(--primary); color: #fff; border-color: var(--primary); }

  .scoreboard {
    display: grid; grid-template-columns: repeat(4, minmax(110px, 1fr)); gap: 10px; margin-bottom: 14px;
  }
  @media (max-width: 680px) { .scoreboard { grid-template-columns: repeat(2, 1fr); } }
  .score-tile {
    background: var(--surface2); border: 1px solid var(--border); border-radius: 10px;
    padding: 12px 14px; text-align: center;
  }
  .score-num { font-size: 28px; font-weight: 900; line-height: 1.1; }
  .score-lbl { font-size: 12px; color: var(--muted); margin-top: 4px; font-weight: 600; }
  .c-ac { color: var(--ac); } .c-wa { color: var(--wa); } .c-blue { color: #60a5fa; }

  .progress-wrap { height: 9px; background: var(--surface3); border: 1px solid var(--border); border-radius: 999px; overflow: hidden; margin-bottom: 12px; }
  .progress-fill { height: 100%; width: 0%; background: linear-gradient(90deg, #22c55e, #3b82f6); transition: width 0.2s ease; }

  .tc-grid { display: flex; flex-wrap: wrap; gap: 7px; margin-bottom: 14px; }
  .tc-pill {
    min-width: 44px; height: 34px; padding: 0 9px; border-radius: 8px;
    border: 2px solid var(--border); background: var(--surface2); color: var(--muted);
    font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; font-weight: 700;
    cursor: pointer; display: inline-flex; align-items: center; justify-content: center; gap: 3px;
  }
  .tc-pill.ac { background: rgba(34,197,94,0.18); border-color: rgba(34,197,94,0.7); color: var(--ac); }
  .tc-pill.wa { background: rgba(239,68,68,0.18); border-color: rgba(239,68,68,0.7); color: var(--wa); }
  .tc-pill.tle { background: rgba(234,179,8,0.18); border-color: rgba(234,179,8,0.7); color: var(--tle); }
  .tc-pill.re { background: rgba(192,132,252,0.18); border-color: rgba(192,132,252,0.7); color: var(--re); }
  .tc-pill.pe { background: rgba(249,115,22,0.18); border-color: rgba(249,115,22,0.7); color: var(--pe); }
  .tc-pill.no-conn { background: rgba(56,189,248,0.18); border-color: rgba(56,189,248,0.7); color: var(--nc); }

  .tc-list { display: flex; flex-direction: column; gap: 8px; }
  .tc-card { background: var(--surface2); border: 1px solid var(--border); border-left: 4px solid var(--border); border-radius: 9px; overflow: hidden; }
  .tc-card.ac { border-left-color: var(--ac); }
  .tc-card.wa { border-left-color: var(--wa); }
  .tc-card.tle { border-left-color: var(--tle); }
  .tc-card.re { border-left-color: var(--re); }
  .tc-card.pe { border-left-color: var(--pe); }
  .tc-card.no-conn { border-left-color: var(--nc); }
  .tc-card summary { list-style: none; display: flex; align-items: center; gap: 10px; padding: 10px 14px; cursor: pointer; }
  .tc-card summary::-webkit-details-marker { display: none; }
  .tc-num { font-family: ui-monospace, Consolas, monospace; font-weight: 800; min-width: 38px; font-size: 13px; }
  .vpill { font-size: 11.5px; font-weight: 700; padding: 2px 9px; border-radius: 999px; white-space: nowrap; }
  .vpill-ac { background: rgba(34,197,94,0.16); color: var(--ac); }
  .vpill-wa { background: rgba(239,68,68,0.16); color: var(--wa); }
  .vpill-tle { background: rgba(234,179,8,0.16); color: var(--tle); }
  .vpill-re { background: rgba(192,132,252,0.16); color: var(--re); }
  .vpill-pe { background: rgba(249,115,22,0.16); color: var(--pe); }
  .vpill-no-conn { background: rgba(56,189,248,0.16); color: var(--nc); }
  .tc-msg { flex: 1; font-size: 12.5px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .tc-ms { font-family: ui-monospace, Consolas, monospace; font-size: 12px; color: var(--muted); }
  .tc-body { padding: 11px 14px 14px; border-top: 1px solid var(--border); display: grid; gap: 8px; }
  .io-box { background: var(--surface3); border: 1px solid var(--border); border-radius: 7px; padding: 9px 11px; }
  .io-box.warn { border-color: rgba(239,68,68,0.5); }
  .io-box.diff { border-color: rgba(234,179,8,0.5); }
  .io-lbl { font-size: 10.5px; text-transform: uppercase; letter-spacing: 0.7px; color: var(--muted); font-weight: 700; margin-bottom: 4px; }
  pre { margin: 0; font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; white-space: pre-wrap; word-break: break-word; }

  .empty { text-align: center; padding: 34px 16px; color: var(--muted); font-size: 14px; line-height: 1.7; }
  .hidden { display: none !important; }
</style>
</head>
<body>

<header class="topbar">
  <div class="brand">
    <div class="logo">PJ</div>
    <span>PTIT NetworkLab</span>
    <span class="sub-tag">Local Judge · DB-PTIT</span>
    <span class="sub-tag" id="javaBadge">Java 21</span>
  </div>
  <div class="top-actions">
    <button class="btn btn-sm" id="btnTheme">Sáng / Tối</button>
    <button class="btn btn-sm btn-danger" id="btnShutdown">Tắt ứng dụng</button>
  </div>
</header>

<div class="layout">
  <!-- Left: Search & Pick 163 Exercises -->
  <aside class="sidebar">
    <div class="sidebar-head">
      <input id="searchBox" class="search" type="text" placeholder="Tìm mã bài (VD: C89DAB45, BANK1201)...">
      <div class="gtabs" id="groupTabs">
        <button class="gtab active" data-g="ALL">Tất cả</button>
        <button class="gtab" data-g="TCP">TCP</button>
        <button class="gtab" data-g="UDP">UDP</button>
        <button class="gtab" data-g="RMI">RMI</button>
        <button class="gtab" data-g="SOAP">SOAP</button>
      </div>
      <div class="ex-count" id="exCount">Đang tải danh sách bài tập...</div>
    </div>
    <div class="ex-list" id="exList"></div>
  </aside>

  <!-- Right: Exercise Info + Live 20-Case Results -->
  <main class="main">
    <section class="card">
      <div class="head-row">
        <div>
          <div class="title-line">
            <h2 id="exCode">Chọn một bài tập bên trái</h2>
            <span class="badge badge-proto hidden" id="exProto"></span>
            <span class="badge badge-off hidden" id="exSection"></span>
            <span class="badge badge-off" id="srvStatus"><span class="dot"></span>CHƯA BẬT</span>
          </div>
          <p class="task-desc" id="exTask">Bấm chọn bài ở cột bên trái để bật server. Sau đó chỉ cần bấm <b>Run</b> 1 lần trong <b>NetBeans / IntelliJ</b> — hệ thống sẽ tự chạy đủ 20 testcase và hiện số test đúng / test sai ngay bên dưới.</p>
        </div>
      </div>

      <details class="statement-box hidden" id="statementBox" open>
        <summary>
          <span>Đầu bài đầy đủ (nguyên văn từ Ngân hàng đề)</span>
          <span style="font-size:11.5px;color:var(--muted);font-weight:500">Bấm để thu gọn / mở rộng</span>
        </summary>
        <div class="statement-body" id="statementBody"></div>
        <div class="statement-tip" id="statementTip"></div>
      </details>

      <div class="endpoint-bar hidden" id="endpointBar">
        <div>
          Server đang lắng nghe: <span class="endpoint-addr" id="endpointAddr">—</span>
        </div>
        <div class="port-row">
          <label style="font-size:12.5px;color:var(--muted)">
            Đổi cổng:
            <input id="portInput" class="port-input" type="number" min="1" max="65535">
          </label>
          <button class="btn btn-sm btn-danger hidden" id="btnStopRun" type="button">■ Dừng chấm</button>
          <button class="btn btn-sm" id="btnReset" type="button">↻ Xóa kết quả</button>
          <button class="btn btn-sm btn-danger" id="btnStopSrv" type="button">Tắt Server</button>
        </div>
      </div>
      <div id="errBox" class="err-inline hidden"></div>
      <div id="noticeBox" class="notice-inline hidden"></div>
    </section>

    <section class="card">
      <div class="res-head">
        <h3>
          <span id="resTitle">Kết quả chấm bài</span>
          <span class="badge badge-run hidden" id="finalBadge"></span>
        </h3>
        <div class="filters" id="filters">
          <button class="fbtn active" data-f="all">Tất cả</button>
          <button class="fbtn" data-f="ac">Test đúng</button>
          <button class="fbtn" data-f="fail">Test sai</button>
        </div>
      </div>

      <div class="scoreboard">
        <div class="score-tile">
          <div class="score-num c-blue" id="numTotal">0</div>
          <div class="score-lbl">Tổng số test</div>
        </div>
        <div class="score-tile">
          <div class="score-num c-ac" id="numPass">0</div>
          <div class="score-lbl">Số test đúng</div>
        </div>
        <div class="score-tile">
          <div class="score-num c-wa" id="numFail">0</div>
          <div class="score-lbl">Số test sai</div>
        </div>
        <div class="score-tile">
          <div class="score-num" id="numScore">0.00</div>
          <div class="score-lbl">Điểm (/100)</div>
        </div>
      </div>

      <div class="progress-wrap"><div class="progress-fill" id="progressFill"></div></div>
      <div class="tc-grid" id="tcGrid"></div>

      <div id="emptyMsg" class="empty">
        <b>Chưa có lượt chạy nào.</b><br>
        Chọn bài ở cột bên trái → mở <b>NetBeans / IntelliJ</b> và bấm <b>Run</b> 1 lần duy nhất.<br>
        Hệ thống tự chấm đủ toàn bộ testcase và hiển thị ngay <b>Test đúng / Test sai / Chi tiết lỗi</b> tại đây!
      </div>

      <div id="tcList" class="tc-list"></div>
    </section>
  </main>
</div>

<script>
(function() {
  const $ = (id) => document.getElementById(id);

  let exercises = [];
  let selectedGroup = 'ALL';
  let activeCode = null;
  let currentFilter = 'all';

  if (localStorage.getItem('ptit-ui-theme') === 'light') document.body.classList.add('light');
  $('btnTheme').addEventListener('click', () => {
    document.body.classList.toggle('light');
    localStorage.setItem('ptit-ui-theme', document.body.classList.contains('light') ? 'light' : 'dark');
  });

  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function fmtJson(v) {
    if (v === undefined || v === null) return '';
    return typeof v === 'string' ? v : JSON.stringify(v, null, 2);
  }

  async function api(url, opts) {
    const res = await fetch(url, opts);
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || ('HTTP ' + res.status));
    return data;
  }

  function showError(msg) {
    if (!msg) { $('errBox').classList.add('hidden'); return; }
    $('errBox').textContent = msg;
    $('errBox').classList.remove('hidden');
  }

  async function init() {
    try {
      const [exList, st] = await Promise.all([api('/api/exercises'), api('/api/state')]);
      exercises = exList;
      renderExercises();
      applyState(st);
      const es = new EventSource('/api/events');
      es.addEventListener('state', (e) => applyState(JSON.parse(e.data)));
    } catch (e) {
      $('exCount').textContent = 'Lỗi kết nối: ' + e.message;
    }
  }

  function renderExercises() {
    const q = $('searchBox').value.trim().toLowerCase();
    const list = exercises.filter(e => {
      if (selectedGroup !== 'ALL' && e.group !== selectedGroup) return false;
      if (!q) return true;
      return e.code.toLowerCase().includes(q)
        || e.protocol.toLowerCase().includes(q)
        || e.protocolDisplayName.toLowerCase().includes(q)
        || (e.section && e.section.toLowerCase().includes(q))
        || e.task.toLowerCase().includes(q);
    });
    $('exCount').textContent = list.length + ' / ' + exercises.length + ' bài tập';
    const box = $('exList');
    box.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const ex of list) {
      const div = document.createElement('div');
      div.className = 'ex-item' + (activeCode === ex.code ? ' active' : '');
      div.dataset.code = ex.code;
      const secTag = ex.section ? ex.section.split(' ')[0] + (ex.questionNumber ? ' · Câu ' + ex.questionNumber : '') : '';
      div.innerHTML =
        '<div class="ex-top">' +
          '<span class="ex-code">' + esc(ex.code) + (secTag ? ' <span style="font-weight:500;font-size:11.5px;color:var(--muted)">(' + esc(secTag) + ')</span>' : '') + '</span>' +
          '<span class="ex-proto">' + esc(ex.protocol) + ' · ' + ex.testCount + ' ca</span>' +
        '</div>' +
        '<div class="ex-task">' + esc(ex.task) + '</div>';
      div.addEventListener('click', () => startExercise(ex.code, null));
      frag.appendChild(div);
    }
    box.appendChild(frag);
  }

  async function startExercise(code, customPort) {
    showError('');
    activeCode = code;
    highlightSidebar();
    try {
      const body = { questionCode: code };
      if (customPort) body.portOverride = customPort;
      const st = await api('/api/server/start', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      applyState(st);
    } catch (e) {
      showError(e.message);
    }
  }

  function highlightSidebar() {
    document.querySelectorAll('.ex-item').forEach(el => {
      el.classList.toggle('active', el.dataset.code === activeCode);
    });
  }

  function applyState(st) {
    if (!st) return;
    if (st.javaVersion) $('javaBadge').textContent = st.javaVersion;

    if (!st.serverOnline) {
      $('srvStatus').className = 'badge badge-off';
      $('srvStatus').innerHTML = '<span class="dot"></span>CHƯA BẬT';
      $('endpointBar').classList.add('hidden');
      $('noticeBox').classList.add('hidden');
      return;
    }

    activeCode = st.questionCode;
    highlightSidebar();
    $('exCode').textContent = st.questionCode;
    $('exProto').textContent = st.protocolDisplayName + ' (' + st.protocol + ')';
    $('exProto').classList.remove('hidden');
    if (st.section) {
      $('exSection').textContent = st.section;
      $('exSection').classList.remove('hidden');
    } else {
      $('exSection').classList.add('hidden');
    }
    $('exTask').textContent = 'Quy ước bản luyện: ' + st.task;
    if (st.statement) {
      $('statementBody').textContent = st.statement;
      $('statementTip').textContent =
        'Lưu ý khi chạy trên server local: hãy dùng đúng mã câu hỏi qCode = "'
        + st.questionCode + '" và kết nối tới ' + st.endpoint + '.';
      $('statementBox').classList.remove('hidden');
    } else {
      $('statementBox').classList.add('hidden');
    }
    $('endpointBar').classList.remove('hidden');
    $('endpointAddr').textContent = st.endpoint;
    $('portInput').value = st.port;

    const isRunning = st.status === 'RUNNING';
    $('srvStatus').className = 'badge badge-on';
    $('srvStatus').innerHTML = '<span class="dot"></span>' + (isRunning ? 'ĐANG CHẤM...' : 'SẴN SÀNG CHỜ IDE RUN');
    $('btnStopRun').classList.toggle('hidden', !isRunning);

    if (st.infoNotice) {
      $('noticeBox').textContent = st.infoNotice;
      $('noticeBox').classList.remove('hidden');
    } else {
      $('noticeBox').classList.add('hidden');
    }

    const total = st.totalTests || 0;
    const passed = st.passedCount || 0;
    const failed = st.failedCount || 0;
    const completed = st.completedTests || 0;
    const results = st.results || [];

    const extra = [];
    if (st.studentCode) extra.push(st.studentCode);
    if (st.clientLabel) extra.push(st.clientLabel);
    if (st.status === 'DONE' && st.totalRuntimeMs > 0) {
      extra.push((st.totalRuntimeMs / 1000).toFixed(2) + 's');
    }
    $('resTitle').textContent = 'Kết quả ' + st.questionCode + (extra.length ? ' · ' + extra.join(' · ') : '');

    $('numTotal').textContent = total;
    $('numPass').textContent = passed;
    $('numFail').textContent = failed;
    $('numScore').textContent = Number(st.score || 0).toFixed(2);
    $('progressFill').style.width = total > 0 ? Math.round((completed * 100) / total) + '%' : '0%';

    const badge = $('finalBadge');
    badge.classList.remove('hidden', 'badge-ac', 'badge-fail', 'badge-run');
    if (st.status === 'WAITING') {
      badge.classList.add('hidden');
    } else if (st.status === 'RUNNING') {
      badge.textContent = 'ĐANG CHẤM (' + completed + '/' + total + ')';
      badge.classList.add('badge-run');
    } else if (st.finalVerdict === 'ACCEPTED') {
      badge.textContent = 'ACCEPTED (' + passed + '/' + total + ')';
      badge.classList.add('badge-ac');
    } else {
      badge.textContent = (st.finalVerdict || 'FAILED') + ' (' + passed + '/' + total + ')';
      badge.classList.add('badge-fail');
    }

    // 20-pill status grid
    const byId = {};
    for (const r of results) byId[r.testId] = r;
    const grid = $('tcGrid');
    grid.innerHTML = '';
    for (let i = 1; i <= total; i++) {
      const r = byId[i];
      const pill = document.createElement('button');
      pill.type = 'button';
      pill.className = 'tc-pill' + (r ? ' ' + (r.cssClass || 'wa') : '');
      const mark = r ? (r.verdict === 'AC' ? '✓' : '✗') : '';
      pill.textContent = (mark ? mark + ' ' : '') + String(i).padStart(2, '0');
      pill.addEventListener('click', () => {
        const el = document.getElementById('tc-card-' + i);
        if (el) { el.open = true; el.scrollIntoView({ behavior: 'smooth', block: 'center' }); }
      });
      grid.appendChild(pill);
    }

    if (!results.length) {
      $('emptyMsg').classList.remove('hidden');
      $('tcList').innerHTML = '';
      return;
    }
    $('emptyMsg').classList.add('hidden');
    renderResults(results);
  }

  function renderResults(results) {
    const list = $('tcList');
    list.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const tr of results) {
      const css = tr.cssClass || (tr.verdict === 'AC' ? 'ac' : 'wa');
      const isAc = tr.verdict === 'AC';
      const details = document.createElement('details');
      details.id = 'tc-card-' + tr.testId;
      details.className = 'tc-card ' + css;
      details.dataset.ac = isAc ? '1' : '0';
      if (!isAc) details.open = true;
      if ((currentFilter === 'ac' && !isAc) || (currentFilter === 'fail' && isAc)) {
        details.classList.add('hidden');
      }

      let body = '';
      if (tr.input !== undefined) body += ioBlock('Input', fmtJson(tr.input), '');
      if (tr.expected !== undefined) body += ioBlock('Expected', fmtJson(tr.expected), '');
      if (tr.submitted !== undefined) body += ioBlock('Submitted', fmtJson(tr.submitted), tr.verdict === 'WA' ? 'warn' : '');
      if (tr.diffDetails) body += ioBlock('Phân tích khác biệt', tr.diffDetails, 'diff');
      if (tr.errorMessage) body += ioBlock('Nguyên nhân lỗi', tr.errorMessage, 'warn');
      if (tr.clientStdout) body += ioBlock('Client stdout', tr.clientStdout, '');
      if (tr.clientStderr) body += ioBlock('Client stderr', tr.clientStderr, 'warn');

      details.innerHTML =
        '<summary>' +
          '<span class="tc-num">#' + String(tr.testId).padStart(2, '0') + '</span>' +
          '<span class="vpill vpill-' + css + '">' + esc(tr.verdictLabel || tr.verdict) + '</span>' +
          '<span class="tc-msg">' + esc(tr.errorMessage || (isAc ? 'Đạt' : '')) + '</span>' +
          '<span class="tc-ms">' + esc(tr.executionTimeMs) + ' ms</span>' +
        '</summary>' +
        '<div class="tc-body">' + body + '</div>';
      frag.appendChild(details);
    }
    list.appendChild(frag);
  }

  function ioBlock(title, content, cls) {
    return '<div class="io-box ' + cls + '"><div class="io-lbl">' + esc(title) + '</div><pre>' + esc(content) + '</pre></div>';
  }

  // Events
  $('groupTabs').addEventListener('click', (e) => {
    const btn = e.target.closest('.gtab');
    if (!btn) return;
    selectedGroup = btn.dataset.g;
    document.querySelectorAll('.gtab').forEach(b => b.classList.toggle('active', b === btn));
    renderExercises();
  });
  $('searchBox').addEventListener('input', renderExercises);

  $('portInput').addEventListener('change', () => {
    if (!activeCode) return;
    const p = $('portInput').value.trim();
    if (p) startExercise(activeCode, Number(p));
  });

  $('btnStopRun').addEventListener('click', () => api('/api/server/stop-run', { method: 'POST' }));
  $('btnReset').addEventListener('click', () => api('/api/server/reset', { method: 'POST' }));
  $('btnStopSrv').addEventListener('click', () => api('/api/server/stop', { method: 'POST' }));

  $('filters').addEventListener('click', (e) => {
    const btn = e.target.closest('.fbtn');
    if (!btn) return;
    currentFilter = btn.dataset.f;
    document.querySelectorAll('#filters .fbtn').forEach(b => b.classList.toggle('active', b === btn));
    document.querySelectorAll('#tcList .tc-card').forEach(c => {
      const isAc = c.dataset.ac === '1';
      c.classList.toggle('hidden', (currentFilter === 'ac' && !isAc) || (currentFilter === 'fail' && isAc));
    });
  });

  $('btnShutdown').addEventListener('click', async () => {
    if (!confirm('Tắt PTIT NetworkLab Local Server?')) return;
    await api('/api/shutdown', { method: 'POST' }).catch(() => {});
    document.body.innerHTML =
      '<div style="display:grid;place-items:center;height:100vh;text-align:center;padding:20px">' +
      '<div><h2>Đã tắt PTIT NetworkLab Local Server</h2>' +
      '<p style="color:#94a3b8">Bạn có thể đóng tab này. Nhấp đúp <b>judge-ui.cmd</b> để mở lại.</p></div></div>';
  });

  init();
})();
</script>
</body>
</html>
""";
}
