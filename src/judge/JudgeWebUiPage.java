package judge;

/**
 * Clean, minimal DB-PTIT-style Web UI:
 * - Shows Exercise Name / Code / Protocol
 * - Runs all 20 testcases in 1 shot (via button, Ctrl+S auto-watch in IDE, or synced IDE Run)
 * - Displays big clear Passed / Failed counts, 20-test status grid, and error details
 * - Also offers 1-click Live IDE Server mode for breakpoint debugging in NetBeans/IntelliJ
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
<title>PTIT NetworkLab · Judge UI</title>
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
    padding: 8px 14px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--text); cursor: pointer; font-size: 13px; font-weight: 600;
  }
  .btn:hover:not(:disabled) { border-color: var(--primary); }
  .btn:disabled { opacity: 0.45; cursor: not-allowed; }
  .btn-primary { background: var(--primary); border-color: var(--primary); color: #fff; }
  .btn-primary:hover:not(:disabled) { background: var(--primary-hover); }
  .btn-danger { background: rgba(239,68,68,0.14); border-color: rgba(239,68,68,0.45); color: #f87171; }
  .btn-danger:hover:not(:disabled) { background: rgba(239,68,68,0.26); }
  .btn-sm { padding: 5px 10px; font-size: 12px; }

  .layout { display: grid; grid-template-columns: 320px 1fr; height: calc(100vh - 54px); overflow: hidden; }
  @media (max-width: 920px) {
    .layout { grid-template-columns: 1fr; height: auto; overflow: visible; }
    .sidebar { max-height: 330px; }
  }

  /* Sidebar */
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

  /* Main */
  .main { overflow-y: auto; padding: 18px 22px 48px; display: flex; flex-direction: column; gap: 16px; }
  .card { background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 18px 20px; }

  .title-line { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .title-line h2 { margin: 0; font-size: 22px; font-family: ui-monospace, Consolas, monospace; }
  .badge { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 700; padding: 3px 10px; border-radius: 999px; }
  .badge-proto { background: rgba(59,130,246,0.15); color: #60a5fa; border: 1px solid rgba(59,130,246,0.35); }
  .badge-port { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); font-family: ui-monospace, Consolas, monospace; }
  .badge-ac { background: rgba(34,197,94,0.18); color: var(--ac); border: 1px solid rgba(34,197,94,0.5); }
  .badge-fail { background: rgba(239,68,68,0.18); color: var(--wa); border: 1px solid rgba(239,68,68,0.5); }
  .badge-run { background: rgba(59,130,246,0.18); color: #60a5fa; border: 1px solid rgba(59,130,246,0.5); }
  .task-desc { margin: 8px 0 0; font-size: 14px; color: var(--muted); line-height: 1.5; }

  /* Simple 1-line Client Bar */
  .client-bar {
    margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--border);
    display: flex; flex-direction: column; gap: 10px;
  }
  .input-row { display: flex; gap: 8px; flex-wrap: wrap; }
  .input {
    flex: 1; min-width: 240px; padding: 9px 12px; border-radius: 8px;
    border: 1px solid var(--border); background: var(--surface3); color: var(--text); font-size: 13px; outline: none;
  }
  .input:focus { border-color: var(--primary); }
  .action-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .chk {
    display: inline-flex; align-items: center; gap: 7px; font-size: 13px; font-weight: 600;
    padding: 7px 12px; border-radius: 8px; border: 1px solid var(--border); background: var(--surface2); cursor: pointer; user-select: none;
  }
  .chk.on { border-color: rgba(34,197,94,0.6); background: rgba(34,197,94,0.12); color: var(--ac); }
  .err-inline { color: var(--wa); font-size: 13px; font-weight: 600; }

  /* Big DB-PTIT Scoreboard */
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
  .tc-pill.current { box-shadow: 0 0 0 2px rgba(59,130,246,0.5); border-color: var(--primary); }

  /* Result list */
  .res-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
  .res-head h3 { margin: 0; font-size: 15px; display: flex; align-items: center; gap: 10px; }
  .filters { display: flex; gap: 6px; flex-wrap: wrap; }
  .fbtn { padding: 4px 10px; border-radius: 7px; border: 1px solid var(--border); background: var(--surface2); color: var(--muted); font-size: 12px; font-weight: 600; cursor: pointer; }
  .fbtn.active { background: var(--primary); color: #fff; border-color: var(--primary); }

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

  .alert { background: rgba(239,68,68,0.12); border: 1px solid rgba(239,68,68,0.45); border-radius: 9px; padding: 12px 14px; margin-bottom: 12px; }
  .alert h4 { margin: 0 0 6px; color: var(--wa); font-size: 14px; }
  .live-banner {
    margin-top: 10px; padding: 10px 14px; border-radius: 9px;
    background: rgba(34,197,94,0.1); border: 1px solid rgba(34,197,94,0.4);
    display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; font-size: 13px;
  }
  .empty { text-align: center; padding: 30px 16px; color: var(--muted); font-size: 13.5px; line-height: 1.65; }
  .hidden { display: none !important; }
</style>
</head>
<body>

<header class="topbar">
  <div class="brand">
    <div class="logo">PJ</div>
    <span>PTIT NetworkLab</span>
    <span class="sub-tag">Chấm 1 lượt 20 ca · DB-PTIT</span>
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
      <div class="ex-count" id="exCount">Đang tải...</div>
    </div>
    <div class="ex-list" id="exList"></div>
  </aside>

  <!-- Right: DB-PTIT Scoreboard + Live Errors -->
  <main class="main">
    <!-- Card 1: Exercise + 1-line Client selector -->
    <section class="card">
      <div class="title-line">
        <h2 id="exCode">C89DAB45</h2>
        <span class="badge badge-proto" id="exProto">—</span>
        <span class="badge badge-port" id="exPort">—</span>
        <span class="badge badge-port" id="exTotalBadge">20 testcase</span>
      </div>
      <p class="task-desc" id="exTask">Chọn một bài tập ở danh sách bên trái.</p>

      <div class="client-bar">
        <div class="input-row">
          <input id="clientPath" class="input" type="text" placeholder="Chọn file Client.java trong project NetBeans / IntelliJ của bạn...">
          <button class="btn" id="btnPickFile" type="button">Chọn file .java...</button>
        </div>
        <div class="action-row">
          <button class="btn btn-primary" id="btnRunAll" type="button">▶ Chấm 1 lượt (toàn bộ testcase)</button>
          <button class="btn btn-danger hidden" id="btnStopBatch" type="button">■ Dừng chấm</button>
          <label class="chk" id="watchLabel" title="Mỗi lần bạn bấm Ctrl+S lưu file trong NetBeans / IntelliJ, hệ thống tự chạy đủ 20 ca và báo kết quả ngay!">
            <input id="chkWatch" type="checkbox">
            ⚡ Tự chấm 20 ca khi bấm Ctrl+S trong IDE
          </label>
          <button class="btn btn-sm" id="btnToggleLive" type="button" style="margin-left:auto" title="Bật server lắng nghe khi bạn muốn đặt breakpoint và bấm Run debug từng ca trong IDE">
            Debug IDE từng ca
          </button>
        </div>
        <div id="errBox" class="err-inline hidden"></div>
      </div>

      <!-- Optional Live IDE Debug Banner -->
      <div id="liveBanner" class="live-banner hidden">
        <div>
          <b>● Server debug IDE đang mở:</b> <code id="liveEndpoint">—</code>
          · Đang chờ ca <b id="liveCur">#01</b> (bấm Run trong NetBeans/IntelliJ)
        </div>
        <div style="display:flex;gap:6px">
          <button class="btn btn-sm" id="btnLiveReset" type="button">Reset về ca #1</button>
          <button class="btn btn-sm btn-danger" id="btnLiveStop" type="button">Tắt debug IDE</button>
        </div>
      </div>
    </section>

    <!-- Card 2: Scoreboard & Detailed Results -->
    <section class="card">
      <div class="res-head">
        <h3>
          <span id="resTitle">Kết quả chấm bài</span>
          <span class="badge badge-run hidden" id="finalBadge">—</span>
        </h3>
        <div class="filters" id="filters">
          <button class="fbtn active" data-f="all">Tất cả</button>
          <button class="fbtn" data-f="ac">Đúng (AC)</button>
          <button class="fbtn" data-f="fail">Chỉ xem ca sai</button>
        </div>
      </div>

      <!-- 4 Big Score Tiles -->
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

      <!-- 20-Test Visual Grid -->
      <div class="tc-grid" id="tcGrid"></div>

      <div id="compileErrBox" class="alert hidden">
        <h4>Lỗi biên dịch (Compilation Error)</h4>
        <pre id="compileErrText"></pre>
      </div>
      <div id="sysErrBox" class="alert hidden">
        <h4>Lỗi hệ thống</h4>
        <pre id="sysErrText"></pre>
      </div>

      <div id="emptyMsg" class="empty">
        <b>Cách dùng nhanh nhất (0 cấu hình):</b><br>
        1. Chọn bài ở cột bên trái → chọn file <b>Client.java</b> của bạn (chỉ cần chọn 1 lần).<br>
        2. Bật <b>⚡ Tự chấm 20 ca khi bấm Ctrl+S</b> → từ giờ cứ viết code trong NetBeans/IntelliJ rồi bấm <b>Ctrl+S</b>, hệ thống tự chạy 1 lượt đủ 20 ca và báo <b>Số test đúng / Số test sai</b> + chi tiết lỗi ngay tại đây!<br>
        <i>(Hoặc chạy từ nút Run Configuration của IDE gọi <code>judge.cmd</code> — terminal IDE và màn hình này sẽ cập nhật song song.)</i>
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
  let state = {};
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
      applyState(st, true);
      const es = new EventSource('/api/events');
      es.addEventListener('state', (e) => applyState(JSON.parse(e.data), false));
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
        || e.task.toLowerCase().includes(q);
    });
    $('exCount').textContent = list.length + ' / ' + exercises.length + ' bài tập';
    const box = $('exList');
    box.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const ex of list) {
      const div = document.createElement('div');
      div.className = 'ex-item' + (state.selectedCode === ex.code ? ' active' : '');
      div.dataset.code = ex.code;
      div.innerHTML =
        '<div class="ex-top">' +
          '<span class="ex-code">' + esc(ex.code) + '</span>' +
          '<span class="ex-proto">' + esc(ex.protocol) + ' · ' + ex.testCount + ' ca</span>' +
        '</div>' +
        '<div class="ex-task">' + esc(ex.task) + '</div>';
      div.addEventListener('click', () => selectExercise(ex.code));
      frag.appendChild(div);
    }
    box.appendChild(frag);
  }

  async function selectExercise(code) {
    showError('');
    try {
      const st = await api('/api/select', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ questionCode: code, clientPath: $('clientPath').value.trim() })
      });
      applyState(st, false);
      if (st.live && st.live.running) {
        await api('/api/live/start', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ questionCode: code })
        });
      }
    } catch (e) {
      showError(e.message);
    }
  }

  function applyState(st, syncInput) {
    state = st || {};
    if (st.javaVersion) $('javaBadge').textContent = st.javaVersion;
    if (syncInput && st.clientPath && !$('clientPath').value) {
      $('clientPath').value = st.clientPath;
    }

    document.querySelectorAll('.ex-item').forEach(el => {
      el.classList.toggle('active', el.dataset.code === st.selectedCode);
    });

    if (st.exercise) {
      $('exCode').textContent = st.exercise.code;
      $('exProto').textContent = st.exercise.protocolDisplayName + ' (' + st.exercise.protocol + ')';
      $('exPort').textContent = 'Cổng ' + st.exercise.defaultPort;
      $('exTotalBadge').textContent = st.exercise.testCount + ' testcase';
      $('exTask').textContent = st.exercise.task;
      $('btnRunAll').textContent = '▶ Chấm 1 lượt (' + st.exercise.testCount + ' ca)';
    }

    const watchOn = !!st.watchEnabled;
    $('chkWatch').checked = watchOn;
    $('watchLabel').classList.toggle('on', watchOn);

    const running = !!st.batchRunning;
    $('btnRunAll').disabled = running;
    $('btnStopBatch').classList.toggle('hidden', !running);

    const liveOn = st.live && st.live.running;
    $('liveBanner').classList.toggle('hidden', !liveOn);
    $('btnToggleLive').textContent = liveOn ? '● Đang mở Debug IDE' : 'Debug IDE từng ca';
    if (liveOn) {
      $('liveEndpoint').textContent = st.live.endpoint;
      $('liveCur').textContent = '#' + String(st.live.currentTestIndex).padStart(2, '0') + '/' + st.live.totalTests;
      renderLiveModeResults(st.live);
      return;
    }

    renderBatchResults(st.batch || {});
  }

  function renderBatchResults(b) {
    $('compileErrBox').classList.add('hidden');
    $('sysErrBox').classList.add('hidden');

    if (!b || !b.questionCode) {
      $('numTotal').textContent = state.exercise ? state.exercise.testCount : 0;
      $('numPass').textContent = '0';
      $('numFail').textContent = '0';
      $('numScore').textContent = '0.00';
      $('progressFill').style.width = '0%';
      $('finalBadge').classList.add('hidden');
      $('tcGrid').innerHTML = '';
      $('tcList').innerHTML = '';
      $('emptyMsg').classList.remove('hidden');
      return;
    }

    $('emptyMsg').classList.add('hidden');
    const total = b.totalTests || 0;
    const passed = b.passed || 0;
    const failed = b.failed || 0;
    const tests = b.tests || [];
    const score = Number(b.score || 0).toFixed(2);

    $('resTitle').textContent = 'Kết quả bài ' + b.questionCode + (b.clientLabel ? ' · ' + b.clientLabel : '');
    $('numTotal').textContent = total;
    $('numPass').textContent = passed;
    $('numFail').textContent = failed;
    $('numScore').textContent = score;
    $('progressFill').style.width = total > 0 ? Math.round((tests.length * 100) / total) + '%' : '0%';

    const badge = $('finalBadge');
    badge.classList.remove('hidden', 'badge-ac', 'badge-fail', 'badge-run');
    if (b.running) {
      badge.textContent = 'ĐANG CHẤM (' + tests.length + '/' + total + ')';
      badge.classList.add('badge-run');
    } else if (b.finalVerdict === 'ACCEPTED') {
      badge.textContent = 'ACCEPTED (' + passed + '/' + total + ')';
      badge.classList.add('badge-ac');
    } else {
      badge.textContent = (b.finalVerdict || 'FAILED') + (total > 0 ? ' (' + passed + '/' + total + ')' : '');
      badge.classList.add('badge-fail');
    }

    if (b.compileSuccess === false && b.compileDiagnostics) {
      $('compileErrText').textContent = b.compileDiagnostics;
      $('compileErrBox').classList.remove('hidden');
    }
    if (b.systemError) {
      $('sysErrText').textContent = b.systemError;
      $('sysErrBox').classList.remove('hidden');
    }

    // Build 20-pill status grid
    const byId = {};
    for (const t of tests) byId[t.testId] = t;
    const grid = $('tcGrid');
    grid.innerHTML = '';
    for (let i = 1; i <= total; i++) {
      const t = byId[i];
      const pill = document.createElement('button');
      pill.type = 'button';
      pill.className = 'tc-pill' + (t ? ' ' + (t.cssClass || 'wa') : '');
      const mark = t ? (t.verdict === 'AC' ? '✓' : '✗') : '';
      pill.textContent = (mark ? mark + ' ' : '') + String(i).padStart(2, '0');
      pill.addEventListener('click', () => {
        const el = document.getElementById('tc-card-' + i);
        if (el) { el.open = true; el.scrollIntoView({ behavior: 'smooth', block: 'center' }); }
      });
      grid.appendChild(pill);
    }

    renderTestCards(tests);
  }

  function renderLiveModeResults(live) {
    $('compileErrBox').classList.add('hidden');
    $('sysErrBox').classList.add('hidden');
    $('emptyMsg').classList.toggle('hidden', (live.submissions || []).length > 0);

    const total = live.totalTests || 0;
    const passed = live.passed || 0;
    const failed = live.failed || 0;
    $('resTitle').textContent = 'Server Debug IDE · ' + live.questionCode;
    $('numTotal').textContent = total;
    $('numPass').textContent = passed;
    $('numFail').textContent = failed;
    $('numScore').textContent = total > 0 ? ((passed * 100) / total).toFixed(2) : '0.00';
    $('progressFill').style.width = total > 0 ? Math.round((passed * 100) / total) + '%' : '0%';
    $('finalBadge').classList.add('hidden');

    const grid = $('tcGrid');
    grid.innerHTML = '';
    const statuses = live.statuses || {};
    for (let i = 1; i <= total; i++) {
      const v = statuses[String(i)];
      const pill = document.createElement('button');
      pill.type = 'button';
      let cls = 'tc-pill';
      if (v === 'AC') cls += ' ac';
      else if (v === 'WA') cls += ' wa';
      else if (v === 'PE') cls += ' pe';
      else if (v === 'TLE') cls += ' tle';
      if (i === live.currentTestIndex) cls += ' current';
      pill.className = cls;
      pill.textContent = (v === 'AC' ? '✓ ' : (v ? '✗ ' : '')) + String(i).padStart(2, '0');
      pill.addEventListener('click', () => {
        api('/api/live/select-test', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ testIndex: i })
        });
      });
      grid.appendChild(pill);
    }

    renderTestCards(live.submissions || []);
  }

  function renderTestCards(items) {
    const list = $('tcList');
    list.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const tr of items) {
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
      if (tr.clientStdout) body += ioBlock('Output từ Client (System.out)', tr.clientStdout, '');
      if (tr.clientStderr) body += ioBlock('Client stderr / Exception', tr.clientStderr, 'warn');

      const prefix = tr.timestamp ? '[' + esc(tr.timestamp) + '] ' : '';
      const sv = tr.studentCode ? esc(tr.studentCode) + ' · ' : '';
      details.innerHTML =
        '<summary>' +
          '<span class="tc-num">#' + String(tr.testId).padStart(2, '0') + '</span>' +
          '<span class="vpill vpill-' + css + '">' + esc(tr.verdictLabel || tr.verdict) + '</span>' +
          '<span class="tc-msg">' + prefix + sv + esc(tr.errorMessage || (isAc ? 'Đạt' : '')) + '</span>' +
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

  $('btnPickFile').addEventListener('click', async () => {
    showError('');
    try {
      const res = await api('/api/browse', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ mode: 'file', initial: $('clientPath').value.trim() })
      });
      if (!res.cancelled && res.path) {
        $('clientPath').value = res.path;
        await api('/api/select', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ questionCode: state.selectedCode, clientPath: res.path })
        });
      }
    } catch (e) {
      showError(e.message);
    }
  });

  $('btnRunAll').addEventListener('click', async () => {
    showError('');
    try {
      await api('/api/batch/run', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          questionCode: state.selectedCode,
          clientPath: $('clientPath').value.trim()
        })
      });
    } catch (e) {
      showError(e.message);
    }
  });

  $('btnStopBatch').addEventListener('click', async () => {
    await api('/api/batch/stop', { method: 'POST' }).catch(() => {});
  });

  $('chkWatch').addEventListener('change', async () => {
    showError('');
    const enabled = $('chkWatch').checked;
    const p = $('clientPath').value.trim();
    if (enabled && !p) {
      $('chkWatch').checked = false;
      showError('Hãy chọn file Client.java trước khi bật tự chấm khi Ctrl+S.');
      return;
    }
    await api('/api/watch', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ enabled, questionCode: state.selectedCode, clientPath: p })
    }).catch(e => showError(e.message));
  });

  $('btnToggleLive').addEventListener('click', async () => {
    showError('');
    const liveOn = state.live && state.live.running;
    if (liveOn) {
      await api('/api/live/stop', { method: 'POST' }).catch(e => showError(e.message));
    } else {
      await api('/api/live/start', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ questionCode: state.selectedCode })
      }).catch(e => showError(e.message));
    }
  });

  $('btnLiveStop').addEventListener('click', () => api('/api/live/stop', { method: 'POST' }));
  $('btnLiveReset').addEventListener('click', () => api('/api/live/reset', { method: 'POST' }));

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
    if (!confirm('Tắt PTIT NetworkLab Judge UI?')) return;
    await api('/api/shutdown', { method: 'POST' }).catch(() => {});
    document.body.innerHTML =
      '<div style="display:grid;place-items:center;height:100vh;text-align:center;padding:20px">' +
      '<div><h2>Đã tắt PTIT NetworkLab Judge UI</h2>' +
      '<p style="color:#94a3b8">Bạn có thể đóng tab này. Nhấp đúp <b>judge-ui.cmd</b> để mở lại.</p></div></div>';
  });

  init();
})();
</script>
</body>
</html>
""";
}
