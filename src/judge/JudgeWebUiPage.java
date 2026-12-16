package judge;

/** Clean, minimal DB-PTIT-style local server Web UI (100% offline, zero CDN). */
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
    --ac: #22c55e; --wa: #ef4444; --tle: #eab308; --pe: #f97316;
  }
  body.light {
    --bg: #f1f5f9; --surface: #ffffff; --surface2: #f8fafc; --surface3: #f1f5f9;
    --border: #cbd5e1; --text: #0f172a; --muted: #475569;
  }
  * { box-sizing: border-box; }
  html, body { height: 100%; margin: 0; font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif; background: var(--bg); color: var(--text); }
  button, input { font-family: inherit; }

  /* Navbar */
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
  .btn-primary { background: var(--primary); border-color: var(--primary); color: #fff; }
  .btn-primary:hover:not(:disabled) { background: var(--primary-hover); }
  .btn-danger { background: rgba(239,68,68,0.14); border-color: rgba(239,68,68,0.45); color: #f87171; }
  .btn-danger:hover:not(:disabled) { background: rgba(239,68,68,0.26); }
  .btn-sm { padding: 5px 10px; font-size: 12px; }

  /* Layout */
  .layout { display: grid; grid-template-columns: 330px 1fr; height: calc(100vh - 54px); overflow: hidden; }
  @media (max-width: 920px) {
    .layout { grid-template-columns: 1fr; height: auto; overflow: visible; }
    .sidebar { max-height: 340px; }
  }

  /* Sidebar */
  .sidebar { background: var(--surface); border-right: 1px solid var(--border); display: flex; flex-direction: column; overflow: hidden; }
  .sidebar-head { padding: 12px 14px; border-bottom: 1px solid var(--border); display: flex; flex-direction: column; gap: 9px; }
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
  .ex-top { display: flex; justify-content: space-between; align-items: center; gap: 6px; margin-bottom: 4px; }
  .ex-code { font-family: ui-monospace, Consolas, monospace; font-weight: 800; font-size: 13.5px; }
  .ex-proto { font-size: 11px; padding: 2px 7px; border-radius: 999px; background: var(--surface3); border: 1px solid var(--border); color: var(--muted); font-weight: 600; }
  .ex-task { font-size: 12px; color: var(--muted); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.4; }

  /* Main Area */
  .main { overflow-y: auto; padding: 18px 22px 48px; display: flex; flex-direction: column; gap: 16px; }
  .card { background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 18px 20px; }

  /* Exercise Header */
  .head-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
  .title-line { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .title-line h2 { margin: 0; font-size: 23px; font-family: ui-monospace, Consolas, monospace; }
  .badge { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 700; padding: 4px 10px; border-radius: 999px; }
  .badge-on { background: rgba(34,197,94,0.16); color: var(--ac); border: 1px solid rgba(34,197,94,0.45); }
  .badge-off { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); }
  .badge-proto { background: rgba(59,130,246,0.15); color: #60a5fa; border: 1px solid rgba(59,130,246,0.35); }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: currentColor; }
  .task-desc { margin: 8px 0 0; font-size: 14px; color: var(--muted); line-height: 1.5; }

  .endpoint-bar {
    margin-top: 12px; padding: 10px 14px; border-radius: 9px; background: var(--surface3);
    border: 1px solid var(--border); display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap;
    font-size: 13px;
  }
  .endpoint-addr { font-family: ui-monospace, Consolas, monospace; font-weight: 700; color: #60a5fa; }
  .hint-ide { font-size: 12.5px; color: var(--muted); }

  .controls {
    margin-top: 12px; display: flex; align-items: center; gap: 10px; flex-wrap: wrap;
  }
  .port-input {
    width: 88px; padding: 6px 9px; border-radius: 7px; border: 1px solid var(--border);
    background: var(--surface3); color: var(--text); font-size: 13px; font-family: ui-monospace, Consolas, monospace;
  }
  .chk { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: var(--text); cursor: pointer; user-select: none; }
  .err-inline { color: var(--wa); font-size: 13px; font-weight: 600; margin-top: 8px; }

  /* Testcase Grid */
  .tc-section { margin-top: 16px; padding-top: 14px; border-top: 1px solid var(--border); }
  .tc-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 10px; flex-wrap: wrap; }
  .tc-head-title { font-size: 13px; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: 0.6px; }
  .progress-wrap { height: 7px; background: var(--surface3); border: 1px solid var(--border); border-radius: 999px; overflow: hidden; margin-bottom: 10px; }
  .progress-fill { height: 100%; width: 0%; background: linear-gradient(90deg, #22c55e, #4ade80); transition: width 0.25s ease; }

  .tc-grid { display: flex; flex-wrap: wrap; gap: 7px; }
  .tc-pill {
    min-width: 44px; height: 34px; padding: 0 9px; border-radius: 8px;
    border: 2px solid var(--border); background: var(--surface2); color: var(--muted);
    font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; font-weight: 700;
    cursor: pointer; display: inline-flex; align-items: center; justify-content: center; gap: 4px;
  }
  .tc-pill:hover { border-color: var(--primary); color: var(--text); }
  .tc-pill.current { border-color: var(--primary); color: var(--text); box-shadow: 0 0 0 2px rgba(59,130,246,0.28); }
  .tc-pill.ac { background: rgba(34,197,94,0.18); border-color: rgba(34,197,94,0.65); color: var(--ac); }
  .tc-pill.wa { background: rgba(239,68,68,0.18); border-color: rgba(239,68,68,0.65); color: var(--wa); }
  .tc-pill.pe { background: rgba(249,115,22,0.18); border-color: rgba(249,115,22,0.65); color: var(--pe); }
  .tc-pill.tle { background: rgba(234,179,8,0.18); border-color: rgba(234,179,8,0.65); color: var(--tle); }

  .sample-box { margin-top: 12px; background: var(--surface3); border: 1px solid var(--border); border-radius: 8px; padding: 9px 12px; font-size: 12.5px; }
  .sample-box summary { cursor: pointer; font-weight: 600; color: var(--muted); }
  .sample-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 8px; }
  @media (max-width: 720px) { .sample-grid { grid-template-columns: 1fr; } }
  pre { margin: 0; font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; white-space: pre-wrap; word-break: break-word; }

  /* Live Submission Feed */
  .feed-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
  .feed-head h3 { margin: 0; font-size: 15px; }
  .filters { display: flex; gap: 6px; flex-wrap: wrap; }
  .fbtn { padding: 4px 10px; border-radius: 7px; border: 1px solid var(--border); background: var(--surface2); color: var(--muted); font-size: 12px; font-weight: 600; cursor: pointer; }
  .fbtn.active { background: var(--primary); color: #fff; border-color: var(--primary); }

  .sub-list { display: flex; flex-direction: column; gap: 8px; }
  .sub-card { background: var(--surface2); border: 1px solid var(--border); border-left: 4px solid var(--border); border-radius: 9px; overflow: hidden; }
  .sub-card.ac { border-left-color: var(--ac); }
  .sub-card.wa { border-left-color: var(--wa); }
  .sub-card.pe { border-left-color: var(--pe); }
  .sub-card.tle { border-left-color: var(--tle); }
  .sub-card summary { list-style: none; display: flex; align-items: center; gap: 10px; padding: 10px 14px; cursor: pointer; flex-wrap: wrap; }
  .sub-card summary::-webkit-details-marker { display: none; }
  .sub-time { font-family: ui-monospace, Consolas, monospace; font-size: 12px; color: var(--muted); }
  .sub-sv { font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; font-weight: 700; }
  .sub-tc { font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; color: var(--muted); }
  .vpill { font-size: 11.5px; font-weight: 700; padding: 2px 9px; border-radius: 999px; }
  .vpill-ac { background: rgba(34,197,94,0.16); color: var(--ac); }
  .vpill-wa { background: rgba(239,68,68,0.16); color: var(--wa); }
  .vpill-pe { background: rgba(249,115,22,0.16); color: var(--pe); }
  .vpill-tle { background: rgba(234,179,8,0.16); color: var(--tle); }
  .sub-msg { flex: 1; font-size: 12.5px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .sub-ms { font-family: ui-monospace, Consolas, monospace; font-size: 12px; color: var(--muted); }
  .sub-body { padding: 11px 14px 14px; border-top: 1px solid var(--border); display: grid; gap: 8px; }
  .io-box { background: var(--surface3); border: 1px solid var(--border); border-radius: 7px; padding: 9px 11px; }
  .io-box.warn { border-color: rgba(239,68,68,0.5); }
  .io-box.diff { border-color: rgba(234,179,8,0.5); }
  .io-lbl { font-size: 10.5px; text-transform: uppercase; letter-spacing: 0.7px; color: var(--muted); font-weight: 700; margin-bottom: 4px; }
  .empty { text-align: center; padding: 30px 14px; color: var(--muted); font-size: 13.5px; line-height: 1.6; }
  .hidden { display: none !important; }
</style>
</head>
<body>

<header class="topbar">
  <div class="brand">
    <div class="logo">PJ</div>
    <span>PTIT NetworkLab</span>
    <span class="sub-tag">Local Server (DB-PTIT)</span>
    <span class="sub-tag" id="javaBadge">Java 21</span>
  </div>
  <div class="top-actions">
    <button class="btn btn-sm" id="btnTheme">Sáng / Tối</button>
    <button class="btn btn-sm btn-danger" id="btnShutdown">Tắt ứng dụng</button>
  </div>
</header>

<div class="layout">
  <!-- Left: 163 Exercises -->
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

  <!-- Right: Active Server + Live Results -->
  <main class="main">
    <!-- Card 1: Active Exercise & Testcase Grid -->
    <section class="card">
      <div class="head-row">
        <div>
          <div class="title-line">
            <h2 id="exCode">Chọn bài tập bên trái</h2>
            <span class="badge badge-proto hidden" id="exProto"></span>
            <span class="badge badge-off" id="srvStatus"><span class="dot"></span>CHƯA BẬT</span>
          </div>
          <p class="task-desc" id="exTask">Chọn một bài ở cột bên trái — server sẽ tự bật để bạn chạy trực tiếp Client từ NetBeans hoặc IntelliJ.</p>
        </div>
      </div>

      <div class="endpoint-bar hidden" id="endpointBar">
        <div>
          Server đang lắng nghe: <span class="endpoint-addr" id="endpointAddr">—</span>
        </div>
        <div class="hint-ide">Mở NetBeans / IntelliJ và bấm <b>Run</b> để nộp bài trực tiếp</div>
      </div>

      <div class="controls">
        <button class="btn btn-primary" id="btnStart" disabled>▶ Bật Server</button>
        <button class="btn btn-danger hidden" id="btnStop">■ Dừng Server</button>
        <button class="btn hidden" id="btnReset">↻ Reset về ca #1</button>
        <label style="display:inline-flex;align-items:center;gap:6px;font-size:13px;color:var(--muted)">
          Cổng:
          <input id="portInput" class="port-input" type="number" min="1" max="65535" placeholder="Mặc định">
        </label>
        <label class="chk">
          <input id="chkAutoAdvance" type="checkbox" checked>
          Tự chuyển ca tiếp theo khi Accepted
        </label>
      </div>
      <div id="errBox" class="err-inline hidden"></div>

      <!-- Testcase Progress Grid -->
      <div class="tc-section hidden" id="tcSection">
        <div class="tc-head">
          <span class="tc-head-title" id="tcProgressTitle">Tiến độ testcase: 0 / 0</span>
          <span style="font-size:12px;color:var(--muted)">Bấm vào bất kỳ số testcase nào để nhảy tới ca đó</span>
        </div>
        <div class="progress-wrap"><div class="progress-fill" id="progressFill"></div></div>
        <div class="tc-grid" id="tcGrid"></div>

        <details class="sample-box" id="sampleBox">
          <summary id="sampleSummary">Xem dữ liệu Input / Expected của ca hiện tại</summary>
          <div class="sample-grid">
            <div class="io-box"><div class="io-lbl">Input</div><pre id="curInput">—</pre></div>
            <div class="io-box"><div class="io-lbl">Expected</div><pre id="curExpected">—</pre></div>
          </div>
        </details>
      </div>
    </section>

    <!-- Card 2: Live Submissions from NetBeans / IntelliJ -->
    <section class="card">
      <div class="feed-head">
        <h3>Kết quả chấm trực tiếp (Live)</h3>
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
          <div class="filters" id="filters">
            <button class="fbtn active" data-f="all">Tất cả</button>
            <button class="fbtn" data-f="ac">Accepted</button>
            <button class="fbtn" data-f="wa">Wrong Answer</button>
            <button class="fbtn" data-f="pe">Protocol Error</button>
            <button class="fbtn" data-f="tle">Timeout</button>
          </div>
          <button class="btn btn-sm" id="btnClear">Xóa bảng</button>
        </div>
      </div>

      <div id="subEmpty" class="empty">
        Chưa có lượt submit nào.<br>
        Chọn bài ở cột bên trái rồi bấm <b>Run</b> chương trình Java Client trong <b>NetBeans / IntelliJ</b> — kết quả đúng/sai và chi tiết lỗi sẽ tự động hiển thị tại đây.
      </div>
      <div id="subList" class="sub-list"></div>
    </section>
  </main>
</div>

<script>
(function() {
  const $ = (id) => document.getElementById(id);

  let exercises = [];
  let selectedGroup = 'ALL';
  let selectedCode = null;
  let serverState = { running: false };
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
      if (st.javaVersion) $('javaBadge').textContent = st.javaVersion;
      renderExercises();
      applyState(st);
      connectEvents();
    } catch (e) {
      $('exCount').textContent = 'Lỗi kết nối: ' + e.message;
    }
  }

  function connectEvents() {
    const es = new EventSource('/api/events');
    es.addEventListener('state', (e) => {
      applyState(JSON.parse(e.data));
    });
    es.addEventListener('submission', (e) => {
      // State event also arrives right after; no duplicate rendering needed
    });
  }

  function renderExercises() {
    const q = $('searchBox').value.trim().toLowerCase();
    const list = exercises.filter(e => {
      if (selectedGroup !== 'ALL' && e.group !== selectedGroup) return false;
      if (!q) return true;
      return e.code.toLowerCase().includes(q)
        || e.protocol.toLowerCase().includes(q)
        || e.protocolDisplayName.toLowerCase().includes(q)
        || e.task.toLowerCase().includes(q);
    });
    $('exCount').textContent = list.length + ' / ' + exercises.length + ' bài tập';
    const box = $('exList');
    box.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const ex of list) {
      const div = document.createElement('div');
      div.className = 'ex-item' + (selectedCode === ex.code ? ' active' : '');
      div.dataset.code = ex.code;
      div.innerHTML =
        '<div class="ex-top">' +
          '<span class="ex-code">' + esc(ex.code) + '</span>' +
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
    selectedCode = code;
    highlightSidebar();
    try {
      const body = {
        questionCode: code,
        autoAdvance: $('chkAutoAdvance').checked
      };
      if (customPort) body.portOverride = customPort;
      const st = await api('/api/server/start', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });
      applyState(st);
    } catch (e) {
      showError(e.message);
      $('btnStart').disabled = false;
    }
  }

  function highlightSidebar() {
    document.querySelectorAll('.ex-item').forEach(el => {
      el.classList.toggle('active', el.dataset.code === selectedCode);
    });
  }

  function applyState(st) {
    serverState = st || { running: false };
    if (st.javaVersion) $('javaBadge').textContent = st.javaVersion;

    if (!st.running) {
      $('srvStatus').className = 'badge badge-off';
      $('srvStatus').innerHTML = '<span class="dot"></span>ĐÃ DỪNG';
      $('endpointBar').classList.add('hidden');
      $('btnStop').classList.add('hidden');
      $('btnReset').classList.add('hidden');
      $('btnStart').classList.remove('hidden');
      $('btnStart').disabled = !selectedCode;
      return;
    }

    selectedCode = st.questionCode;
    highlightSidebar();
    $('exCode').textContent = st.questionCode;
    $('exProto').textContent = st.protocolDisplayName + ' (' + st.protocol + ')';
    $('exProto').classList.remove('hidden');
    $('exTask').textContent = st.task;
    $('srvStatus').className = 'badge badge-on';
    $('srvStatus').innerHTML = '<span class="dot"></span>ĐANG CHẠY';
    $('endpointBar').classList.remove('hidden');
    $('endpointAddr').textContent = st.endpoint;
    $('portInput').value = st.port;
    $('chkAutoAdvance').checked = !!st.autoAdvance;

    $('btnStart').classList.add('hidden');
    $('btnStop').classList.remove('hidden');
    $('btnReset').classList.remove('hidden');
    $('tcSection').classList.remove('hidden');

    // Progress & Testcase pills
    const total = st.totalTests || 0;
    const passed = st.passedCount || 0;
    const cur = st.currentTestIndex || 1;
    $('tcProgressTitle').textContent =
      'Tiến độ: ' + passed + '/' + total + ' testcase đạt  ·  Đang chờ ca #' + String(cur).padStart(2, '0');
    $('progressFill').style.width = total > 0 ? Math.round((passed * 100) / total) + '%' : '0%';

    const grid = $('tcGrid');
    grid.innerHTML = '';
    const statuses = st.statuses || {};
    for (let i = 1; i <= total; i++) {
      const v = statuses[String(i)];
      const btn = document.createElement('button');
      let cls = 'tc-pill';
      if (v === 'AC') cls += ' ac';
      else if (v === 'WA') cls += ' wa';
      else if (v === 'PE') cls += ' pe';
      else if (v === 'TLE') cls += ' tle';
      if (i === cur) cls += ' current';
      btn.className = cls;
      btn.type = 'button';
      btn.title = 'Bấm để chọn testcase #' + i + (v ? ' (' + v + ')' : '');
      const mark = v === 'AC' ? '✓' : (v ? '✗' : (i === cur ? '▶' : ''));
      btn.textContent = (mark ? mark + ' ' : '') + String(i).padStart(2, '0');
      btn.addEventListener('click', () => selectTest(i));
      grid.appendChild(btn);
    }

    if (st.currentTest) {
      $('sampleSummary').textContent = 'Xem dữ liệu Input / Expected của ca hiện tại (#' + String(cur).padStart(2, '0') + ')';
      $('curInput').textContent = fmtJson(st.currentTest.input);
      $('curExpected').textContent = fmtJson(st.currentTest.expected);
    }

    renderSubmissions(st.submissions || []);
  }

  function renderSubmissions(subs) {
    const list = $('subList');
    if (!subs.length) {
      $('subEmpty').classList.remove('hidden');
      list.innerHTML = '';
      return;
    }
    $('subEmpty').classList.add('hidden');
    list.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const s of subs) {
      const css = s.cssClass || 'pe';
      const details = document.createElement('details');
      details.className = 'sub-card ' + css;
      details.dataset.v = css;
      if (s.verdict !== 'AC') details.open = true;
      if (currentFilter !== 'all' && currentFilter !== css) details.classList.add('hidden');

      let body = '';
      if (s.input !== undefined) body += ioBlock('Input', fmtJson(s.input), '');
      if (s.expected !== undefined) body += ioBlock('Expected', fmtJson(s.expected), '');
      if (s.submitted !== undefined) body += ioBlock('Submitted', fmtJson(s.submitted), s.verdict === 'WA' ? 'warn' : '');
      if (s.diffDetails) body += ioBlock('Phân tích khác biệt', s.diffDetails, 'diff');
      if (s.errorMessage) body += ioBlock('Chi tiết lỗi', s.errorMessage, 'warn');

      details.innerHTML =
        '<summary>' +
          '<span class="sub-time">' + esc(s.timestamp) + '</span>' +
          '<span class="sub-sv">' + esc(s.studentCode) + '</span>' +
          '<span class="sub-tc">' + esc(s.questionCode) + ' · Ca #' + String(s.testId).padStart(2, '0') + '/' + s.totalTests + '</span>' +
          '<span class="vpill vpill-' + css + '">' + esc(s.verdictLabel) + '</span>' +
          '<span class="sub-msg">' + esc(s.errorMessage || '') + '</span>' +
          '<span class="sub-ms">' + esc(s.durationMs) + ' ms</span>' +
        '</summary>' +
        '<div class="sub-body">' + body + '</div>';
      frag.appendChild(details);
    }
    list.appendChild(frag);
  }

  function ioBlock(title, content, cls) {
    return '<div class="io-box ' + cls + '"><div class="io-lbl">' + esc(title) + '</div><pre>' + esc(content) + '</pre></div>';
  }

  async function selectTest(idx) {
    await api('/api/server/select-test', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ testIndex: idx })
    }).catch(e => showError(e.message));
  }

  // Controls
  $('groupTabs').addEventListener('click', (e) => {
    const btn = e.target.closest('.gtab');
    if (!btn) return;
    selectedGroup = btn.dataset.g;
    document.querySelectorAll('.gtab').forEach(b => b.classList.toggle('active', b === btn));
    renderExercises();
  });
  $('searchBox').addEventListener('input', renderExercises);

  $('btnStart').addEventListener('click', () => {
    if (!selectedCode) return;
    const p = $('portInput').value.trim();
    startExercise(selectedCode, p ? Number(p) : null);
  });

  $('portInput').addEventListener('change', () => {
    if (!selectedCode || !serverState.running) return;
    const p = $('portInput').value.trim();
    if (p) startExercise(selectedCode, Number(p));
  });

  $('btnStop').addEventListener('click', async () => {
    showError('');
    await api('/api/server/stop', { method: 'POST' }).catch(e => showError(e.message));
  });

  $('btnReset').addEventListener('click', async () => {
    await api('/api/server/reset', { method: 'POST' }).catch(e => showError(e.message));
  });

  $('chkAutoAdvance').addEventListener('change', async () => {
    if (!serverState.running) return;
    await api('/api/server/auto-advance', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ autoAdvance: $('chkAutoAdvance').checked })
    }).catch(e => showError(e.message));
  });

  $('btnClear').addEventListener('click', async () => {
    await api('/api/submissions/clear', { method: 'POST' }).catch(() => {});
  });

  $('filters').addEventListener('click', (e) => {
    const btn = e.target.closest('.fbtn');
    if (!btn) return;
    currentFilter = btn.dataset.f;
    document.querySelectorAll('#filters .fbtn').forEach(b => b.classList.toggle('active', b === btn));
    document.querySelectorAll('#subList .sub-card').forEach(c => {
      c.classList.toggle('hidden', currentFilter !== 'all' && c.dataset.v !== currentFilter);
    });
  });

  $('btnShutdown').addEventListener('click', async () => {
    if (!confirm('Tắt PTIT NetworkLab Local Server?')) return;
    await api('/api/shutdown', { method: 'POST' }).catch(() => {});
    document.body.innerHTML =
      '<div style="display:grid;place-items:center;height:100vh;text-align:center;padding:20px">' +
      '<div><h2>Đã tắt PTIT NetworkLab Local Server</h2>' +
      '<p style="color:#94a3b8">Bạn có thể đóng tab này. Khi muốn luyện tiếp, chỉ cần nhấp đúp <b>judge-ui.cmd</b>.</p></div></div>';
  });

  init();
})();
</script>
</body>
</html>
""";
}
