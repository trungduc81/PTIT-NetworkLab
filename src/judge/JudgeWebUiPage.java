package judge;

/** Self-contained offline Web UI (HTML + CSS + Vanilla JS) served by JudgeWebServer. */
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
<title>PTIT NetworkLab · Auto Judge</title>
<style>
  :root {
    --bg: #0b1120; --surface: #111827; --surface2: #1e293b; --surface3: #0f172a;
    --border: #263248; --text: #f1f5f9; --muted: #94a3b8;
    --primary: #3b82f6; --primary-hover: #2563eb;
    --ac: #22c55e; --wa: #ef4444; --tle: #eab308; --re: #c084fc; --pe: #f97316; --nc: #38bdf8;
    --radius: 12px;
  }
  body.light {
    --bg: #f1f5f9; --surface: #ffffff; --surface2: #f8fafc; --surface3: #f1f5f9;
    --border: #cbd5e1; --text: #0f172a; --muted: #475569;
    --primary: #2563eb; --primary-hover: #1d4ed8;
  }
  * { box-sizing: border-box; }
  html, body { height: 100%; margin: 0; font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif; background: var(--bg); color: var(--text); }
  button, input, select { font-family: inherit; }

  /* Top Navbar */
  .topbar {
    height: 56px; display: flex; align-items: center; justify-content: space-between; gap: 12px;
    padding: 0 20px; background: var(--surface); border-bottom: 1px solid var(--border);
    position: sticky; top: 0; z-index: 20;
  }
  .brand { display: flex; align-items: center; gap: 10px; font-weight: 800; font-size: 16px; letter-spacing: 0.3px; }
  .brand-logo {
    width: 30px; height: 30px; border-radius: 8px; display: grid; place-items: center;
    background: linear-gradient(135deg, #2563eb, #06b6d4); color: #fff; font-weight: 900; font-size: 14px;
  }
  .tag-java { font-size: 12px; color: var(--muted); background: var(--surface2); border: 1px solid var(--border); padding: 3px 9px; border-radius: 999px; font-weight: 600; }
  .top-actions { display: flex; align-items: center; gap: 8px; }
  .btn {
    display: inline-flex; align-items: center; justify-content: center; gap: 6px;
    padding: 8px 14px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--text); cursor: pointer; font-size: 13px; font-weight: 600;
    transition: background 0.15s, border-color 0.15s, opacity 0.15s;
  }
  .btn:hover:not(:disabled) { border-color: var(--primary); }
  .btn:disabled { opacity: 0.5; cursor: not-allowed; }
  .btn-primary { background: var(--primary); border-color: var(--primary); color: #fff; }
  .btn-primary:hover:not(:disabled) { background: var(--primary-hover); }
  .btn-danger { background: rgba(239,68,68,0.15); border-color: rgba(239,68,68,0.5); color: #f87171; }
  .btn-danger:hover:not(:disabled) { background: rgba(239,68,68,0.28); }
  .btn-success { background: rgba(34,197,94,0.16); border-color: rgba(34,197,94,0.45); color: var(--ac); }
  .btn-sm { padding: 5px 10px; font-size: 12px; }

  /* Layout */
  .layout { display: grid; grid-template-columns: 330px 1fr; height: calc(100vh - 56px); overflow: hidden; }
  @media (max-width: 960px) {
    .layout { grid-template-columns: 1fr; height: auto; overflow: visible; }
    .sidebar { max-height: 360px; }
  }

  /* Sidebar */
  .sidebar {
    background: var(--surface); border-right: 1px solid var(--border);
    display: flex; flex-direction: column; overflow: hidden;
  }
  .sidebar-head { padding: 14px; border-bottom: 1px solid var(--border); display: flex; flex-direction: column; gap: 10px; }
  .search-input {
    width: 100%; padding: 9px 12px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface3); color: var(--text); font-size: 13px; outline: none;
  }
  .search-input:focus { border-color: var(--primary); }
  .group-tabs { display: flex; gap: 5px; flex-wrap: wrap; }
  .gtab {
    flex: 1; min-width: 52px; text-align: center; padding: 5px 6px; border-radius: 7px;
    border: 1px solid var(--border); background: var(--surface2); color: var(--muted);
    font-size: 11px; font-weight: 700; cursor: pointer;
  }
  .gtab.active { background: var(--primary); color: #fff; border-color: var(--primary); }
  .ex-count { font-size: 12px; color: var(--muted); }
  .ex-list { overflow-y: auto; flex: 1; padding: 8px; display: flex; flex-direction: column; gap: 6px; }
  .ex-item {
    padding: 10px 12px; border-radius: 10px; border: 1px solid transparent;
    background: var(--surface2); cursor: pointer; transition: border-color 0.12s, background 0.12s;
  }
  .ex-item:hover { border-color: var(--border); }
  .ex-item.selected { border-color: var(--primary); background: rgba(59,130,246,0.12); }
  .ex-top { display: flex; align-items: center; justify-content: space-between; gap: 6px; margin-bottom: 4px; }
  .ex-code { font-family: ui-monospace, Consolas, monospace; font-weight: 800; font-size: 13px; }
  .ex-proto { font-size: 11px; padding: 2px 7px; border-radius: 999px; font-weight: 700; background: var(--surface3); color: var(--muted); border: 1px solid var(--border); }
  .ex-task { font-size: 12px; color: var(--muted); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.4; }

  /* Main Workspace */
  .main { overflow-y: auto; padding: 18px 22px 48px; display: flex; flex-direction: column; gap: 16px; }
  .card {
    background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius);
    padding: 18px 20px;
  }
  .card-title { margin: 0 0 12px; font-size: 15px; font-weight: 700; display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; }

  /* Selected Exercise Header */
  .ex-banner { display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; flex-wrap: wrap; margin-bottom: 12px; }
  .ex-banner h2 { margin: 0; font-size: 22px; display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .pill { display: inline-flex; align-items: center; font-size: 12px; font-weight: 700; padding: 3px 10px; border-radius: 999px; }
  .pill-proto { background: rgba(59,130,246,0.15); color: #60a5fa; border: 1px solid rgba(59,130,246,0.35); }
  .pill-port { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); font-family: ui-monospace, Consolas, monospace; }
  .ex-desc { margin: 6px 0 0; font-size: 14px; color: var(--muted); line-height: 1.5; }
  .sample-box { margin-top: 10px; background: var(--surface3); border: 1px solid var(--border); border-radius: 8px; padding: 10px 12px; font-size: 12px; }
  .sample-box summary { cursor: pointer; font-weight: 600; color: var(--muted); }
  .sample-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 8px; }
  @media (max-width: 700px) { .sample-grid { grid-template-columns: 1fr; } }
  pre { margin: 0; font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; white-space: pre-wrap; word-break: break-word; }

  /* Forms & Tabs */
  .mode-tabs { display: flex; gap: 8px; margin-bottom: 14px; border-bottom: 1px solid var(--border); padding-bottom: 10px; }
  .mtab {
    padding: 7px 14px; border-radius: 8px; border: 1px solid var(--border);
    background: var(--surface2); color: var(--muted); cursor: pointer; font-size: 13px; font-weight: 600;
  }
  .mtab.active { background: var(--primary); color: #fff; border-color: var(--primary); }
  .form-grid { display: grid; gap: 12px; }
  .field { display: flex; flex-direction: column; gap: 5px; }
  .field label { font-size: 12px; font-weight: 700; color: var(--muted); }
  .input-row { display: flex; gap: 8px; }
  .input, .select {
    flex: 1; width: 100%; padding: 9px 11px; border-radius: 8px;
    border: 1px solid var(--border); background: var(--surface3); color: var(--text); font-size: 13px; outline: none;
  }
  .input:focus, .select:focus { border-color: var(--primary); }
  .row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
  .row-3 { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 12px; }
  @media (max-width: 720px) { .row-2, .row-3 { grid-template-columns: 1fr; } }
  .adv-box { background: var(--surface2); border: 1px solid var(--border); border-radius: 9px; padding: 10px 12px; }
  .adv-box summary { cursor: pointer; font-size: 13px; font-weight: 600; color: var(--muted); }
  .adv-content { margin-top: 12px; display: grid; gap: 12px; }
  .run-bar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--border); }
  .run-bar .btn-primary { padding: 10px 22px; font-size: 14px; }

  /* Results & Live Stream */
  .status-strip { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; margin-bottom: 12px; }
  .status-chip { font-size: 12px; padding: 4px 10px; border-radius: 999px; background: var(--surface2); border: 1px solid var(--border); color: var(--muted); font-weight: 600; }
  .status-chip.ok { color: var(--ac); border-color: rgba(34,197,94,0.45); background: rgba(34,197,94,0.12); }
  .status-chip.err { color: var(--wa); border-color: rgba(239,68,68,0.45); background: rgba(239,68,68,0.12); }
  .status-chip.run { color: #60a5fa; border-color: rgba(59,130,246,0.45); background: rgba(59,130,246,0.12); }

  .progress-wrap { height: 10px; background: var(--surface3); border: 1px solid var(--border); border-radius: 999px; overflow: hidden; margin-bottom: 14px; }
  .progress-fill { height: 100%; width: 0%; background: linear-gradient(90deg, #22c55e, #3b82f6); transition: width 0.2s ease; }

  .summary-header { display: flex; justify-content: space-between; align-items: center; gap: 14px; flex-wrap: wrap; margin-bottom: 14px; }
  .big-score { font-size: 28px; font-weight: 800; }
  .big-score span { font-size: 14px; color: var(--muted); font-weight: 500; }
  .verdict-badge { padding: 5px 14px; border-radius: 999px; font-size: 13px; font-weight: 800; letter-spacing: 0.5px; }
  .vb-ac { background: rgba(34,197,94,0.18); color: var(--ac); border: 1px solid rgba(34,197,94,0.5); }
  .vb-fail { background: rgba(239,68,68,0.18); color: var(--wa); border: 1px solid rgba(239,68,68,0.5); }
  .vb-run { background: rgba(59,130,246,0.18); color: #60a5fa; border: 1px solid rgba(59,130,246,0.5); }

  .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(105px, 1fr)); gap: 8px; margin-bottom: 14px; }
  .stat { background: var(--surface2); border: 1px solid var(--border); border-radius: 9px; padding: 10px; text-align: center; }
  .stat-n { font-size: 20px; font-weight: 800; }
  .stat-l { font-size: 11px; color: var(--muted); }
  .c-ac { color: var(--ac); } .c-wa { color: var(--wa); } .c-tle { color: var(--tle); }
  .c-re { color: var(--re); } .c-pe { color: var(--pe); } .c-nc { color: var(--nc); }

  .filters { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 12px; align-items: center; }
  .fbtn { padding: 5px 10px; border-radius: 7px; border: 1px solid var(--border); background: var(--surface2); color: var(--muted); font-size: 12px; font-weight: 600; cursor: pointer; }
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
  .tc-num { font-family: ui-monospace, Consolas, monospace; font-weight: 800; min-width: 34px; font-size: 13px; }
  .vpill { font-size: 11.5px; font-weight: 700; padding: 2px 9px; border-radius: 999px; white-space: nowrap; }
  .vpill-ac { background: rgba(34,197,94,0.16); color: var(--ac); }
  .vpill-wa { background: rgba(239,68,68,0.16); color: var(--wa); }
  .vpill-tle { background: rgba(234,179,8,0.16); color: var(--tle); }
  .vpill-re { background: rgba(192,132,252,0.16); color: var(--re); }
  .vpill-pe { background: rgba(249,115,22,0.16); color: var(--pe); }
  .vpill-no-conn { background: rgba(56,189,248,0.16); color: var(--nc); }
  .vpill-ie { background: rgba(239,68,68,0.28); color: #fecaca; }
  .tc-msg { flex: 1; font-size: 12.5px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .tc-time { font-family: ui-monospace, Consolas, monospace; font-size: 12px; color: var(--muted); }
  .tc-body { padding: 12px 14px 14px; border-top: 1px solid var(--border); display: grid; gap: 8px; }
  .io-box { background: var(--surface3); border: 1px solid var(--border); border-radius: 7px; padding: 9px 11px; }
  .io-box.warn { border-color: rgba(239,68,68,0.5); }
  .io-box.diff { border-color: rgba(234,179,8,0.5); }
  .io-lbl { font-size: 10.5px; text-transform: uppercase; letter-spacing: 0.7px; color: var(--muted); font-weight: 700; margin-bottom: 4px; }

  .alert { background: rgba(239,68,68,0.12); border: 1px solid rgba(239,68,68,0.45); border-radius: 9px; padding: 12px 14px; margin-bottom: 12px; }
  .alert h4 { margin: 0 0 6px; color: var(--wa); font-size: 14px; }
  .notice { background: rgba(234,179,8,0.12); border: 1px solid rgba(234,179,8,0.45); border-radius: 9px; padding: 9px 12px; font-size: 12.5px; color: var(--tle); margin-bottom: 10px; }
  .empty-state { text-align: center; padding: 34px 16px; color: var(--muted); font-size: 14px; }
  .hidden { display: none !important; }

  /* Modal */
  .modal-backdrop {
    position: fixed; inset: 0; background: rgba(0,0,0,0.6); z-index: 50;
    display: flex; align-items: center; justify-content: center; padding: 20px;
  }
  .modal {
    width: 100%; max-width: 820px; max-height: 82vh; background: var(--surface);
    border: 1px solid var(--border); border-radius: 14px; display: flex; flex-direction: column; overflow: hidden;
  }
  .modal-head { padding: 14px 18px; border-bottom: 1px solid var(--border); display: flex; justify-content: space-between; align-items: center; }
  .modal-body { padding: 14px 18px; overflow-y: auto; flex: 1; }
  table.hist-tbl { width: 100%; border-collapse: collapse; font-size: 13px; }
  table.hist-tbl th, table.hist-tbl td { text-align: left; padding: 9px 10px; border-bottom: 1px solid var(--border); }
  table.hist-tbl th { color: var(--muted); font-size: 11.5px; text-transform: uppercase; }
  table.hist-tbl tr:hover td { background: var(--surface2); }
</style>
</head>
<body>

<header class="topbar">
  <div class="brand">
    <div class="brand-logo">PJ</div>
    <span>PTIT NetworkLab · Auto Judge</span>
    <span class="tag-java" id="javaBadge">Java 21</span>
  </div>
  <div class="top-actions">
    <button class="btn btn-sm" id="btnHistory">Lịch sử chấm bài</button>
    <button class="btn btn-sm" id="btnTheme">Giao diện Sáng/Tối</button>
    <button class="btn btn-sm btn-danger" id="btnShutdown" title="Dừng máy chủ giao diện cục bộ">Tắt Server</button>
  </div>
</header>

<div class="layout">
  <!-- Left Sidebar: Exercise Browser -->
  <aside class="sidebar">
    <div class="sidebar-head">
      <input id="searchBox" class="search-input" type="text" placeholder="Tìm mã bài, giao thức, từ khóa...">
      <div class="group-tabs" id="groupTabs">
        <button class="gtab active" data-group="ALL">Tất cả</button>
        <button class="gtab" data-group="TCP">TCP</button>
        <button class="gtab" data-group="UDP">UDP</button>
        <button class="gtab" data-group="RMI">RMI</button>
        <button class="gtab" data-group="SOAP">SOAP</button>
      </div>
      <div class="ex-count" id="exCount">Đang tải danh sách bài tập...</div>
    </div>
    <div class="ex-list" id="exList"></div>
  </aside>

  <!-- Right Workspace -->
  <main class="main">
    <!-- Exercise + Client Config Card -->
    <section class="card">
      <div class="ex-banner">
        <div>
          <h2>
            <span id="selCode">Chọn bài tập</span>
            <span class="pill pill-proto" id="selProto">—</span>
            <span class="pill pill-port" id="selPort">—</span>
          </h2>
          <p class="ex-desc" id="selTask">Hãy chọn một bài tập ở cột bên trái để bắt đầu chấm bài tự động.</p>
        </div>
        <div style="text-align:right">
          <div class="pill pill-port" id="selTestCount">0 testcase</div>
        </div>
      </div>

      <details class="sample-box" id="sampleBox">
        <summary>Xem mẫu Input / Expected của Testcase #1</summary>
        <div class="sample-grid">
          <div class="io-box"><div class="io-lbl">Input #1</div><pre id="sampleInput">—</pre></div>
          <div class="io-box"><div class="io-lbl">Expected #1</div><pre id="sampleExpected">—</pre></div>
        </div>
      </details>

      <div style="margin-top:16px">
        <div class="mode-tabs" id="clientModeTabs">
          <button class="mtab active" data-mode="source">File Java (.java)</button>
          <button class="mtab" data-mode="compiled">Project đã biên dịch (NetBeans / IntelliJ / Maven)</button>
        </div>

        <div class="form-grid">
          <!-- Source Mode -->
          <div id="panelSource" class="form-grid">
            <div class="field">
              <label for="sourceFile">Đường dẫn file Java Client (.java)</label>
              <div class="input-row">
                <input id="sourceFile" class="input" type="text" placeholder="VD: D:\\Java\\Client.java">
                <button class="btn" id="btnBrowseSource" type="button">Chọn file...</button>
              </div>
            </div>
            <div class="field">
              <label for="exampleSelect">Hoặc chọn nhanh Client mẫu có sẵn trong dự án</label>
              <select id="exampleSelect" class="select">
                <option value="">-- Chọn client mẫu (tùy chọn) --</option>
              </select>
            </div>
          </div>

          <!-- Compiled Project Mode -->
          <div id="panelCompiled" class="form-grid hidden">
            <div class="field">
              <label for="classpathInput">Thư mục chứa .class (VD: build\\classes hoặc target\\classes)</label>
              <div class="input-row">
                <input id="classpathInput" class="input" type="text" placeholder="VD: D:\\NetBeansProjects\\LTM\\build\\classes">
                <button class="btn" id="btnBrowseClasspath" type="button">Chọn thư mục...</button>
              </div>
            </div>
            <div class="field">
              <label for="compiledMainClass">Tên Main Class đầy đủ (gồm package nếu có)</label>
              <input id="compiledMainClass" class="input" type="text" placeholder="VD: tcp.Bai08 hoặc Client">
            </div>
          </div>

          <!-- Run Mode & Basic Options -->
          <div class="row-3">
            <div class="field">
              <label for="runMode">Phạm vi chấm</label>
              <select id="runMode" class="select">
                <option value="all">Toàn bộ testcase</option>
                <option value="single">Một testcase cụ thể</option>
                <option value="range">Khoảng testcase (Từ - Đến)</option>
                <option value="failed">Chỉ các testcase sai gần nhất</option>
              </select>
            </div>
            <div class="field" id="fieldSingle" style="display:none">
              <label for="singleTest">Số testcase</label>
              <input id="singleTest" class="input" type="number" min="1" value="1">
            </div>
            <div class="field" id="fieldRangeFrom" style="display:none">
              <label for="fromTest">Từ testcase</label>
              <input id="fromTest" class="input" type="number" min="1" value="1">
            </div>
            <div class="field" id="fieldRangeTo" style="display:none">
              <label for="toTest">Đến testcase</label>
              <input id="toTest" class="input" type="number" min="1" value="5">
            </div>
            <div class="field">
              <label for="timeoutMs">Giới hạn thời gian (ms)</label>
              <input id="timeoutMs" class="input" type="number" min="200" step="500" value="5000">
            </div>
          </div>

          <!-- Advanced Options -->
          <details class="adv-box">
            <summary>Tùy chọn nâng cao (Đổi cổng, Main Class, Source Root, Thư mục .jar)</summary>
            <div class="adv-content">
              <div class="row-2">
                <div class="field">
                  <label for="portOverride">Đổi cổng server (để trống = cổng mặc định)</label>
                  <input id="portOverride" class="input" type="number" min="1" max="65535" placeholder="VD: 2206">
                </div>
                <div class="field">
                  <label for="sourceMainClass">Main Class (để trống = tự nhận diện)</label>
                  <input id="sourceMainClass" class="input" type="text" placeholder="VD: tcp.Bai08">
                </div>
              </div>
              <div class="row-2">
                <div class="field">
                  <label for="sourceRoot">Thư mục mã nguồn phụ thuộc (--source-root)</label>
                  <div class="input-row">
                    <input id="sourceRoot" class="input" type="text" placeholder="Tùy chọn nếu có nhiều file .java">
                    <button class="btn btn-sm" id="btnBrowseSourceRoot" type="button">Chọn...</button>
                  </div>
                </div>
                <div class="field">
                  <label for="libDir">Thư mục thư viện .jar (--lib)</label>
                  <div class="input-row">
                    <input id="libDir" class="input" type="text" placeholder="Tùy chọn nếu dùng thư viện ngoài">
                    <button class="btn btn-sm" id="btnBrowseLib" type="button">Chọn...</button>
                  </div>
                </div>
              </div>
            </div>
          </details>
        </div>

        <div class="run-bar">
          <button class="btn btn-primary" id="btnRun" type="button">▶ Bắt đầu chấm bài</button>
          <button class="btn" id="btnRunFailed" type="button">↻ Chấm lại testcase sai</button>
          <button class="btn btn-danger hidden" id="btnStop" type="button">■ Dừng chấm</button>
          <span id="formError" style="color:var(--wa);font-size:13px;font-weight:600"></span>
        </div>
      </div>
    </section>

    <!-- Live Results Card -->
    <section class="card" id="resultCard">
      <div class="card-title">
        <span>Kết quả chấm bài</span>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button class="btn btn-sm btn-success hidden" id="btnOpenHtml">Mở report.html</button>
        </div>
      </div>

      <div id="resultEmpty" class="empty-state">
        Chưa có phiên chấm nào. Chọn bài tập và file Client rồi nhấn <b>Bắt đầu chấm bài</b>.
      </div>

      <div id="resultContent" class="hidden">
        <div class="status-strip">
          <span class="status-chip" id="chipCompile">[COMPILE] —</span>
          <span class="status-chip" id="chipServer">[SERVER] —</span>
          <span class="status-chip" id="chipProgress">0 / 0</span>
        </div>
        <div id="portNotice" class="notice hidden"></div>
        <div class="progress-wrap"><div class="progress-fill" id="progressFill"></div></div>

        <div class="summary-header">
          <div>
            <div class="big-score"><span id="resScore" style="font-size:28px;color:var(--text);font-weight:800">0.00</span><span>/100</span></div>
            <div style="font-size:13px;color:var(--muted)" id="resSub">Đang chạy...</div>
          </div>
          <div class="verdict-badge vb-run" id="resFinalBadge">ĐANG CHẤM</div>
        </div>

        <div class="stats">
          <div class="stat"><div class="stat-n" id="stTotal">0</div><div class="stat-l">Tổng số</div></div>
          <div class="stat"><div class="stat-n c-ac" id="stAc">0</div><div class="stat-l">Accepted</div></div>
          <div class="stat"><div class="stat-n c-wa" id="stWa">0</div><div class="stat-l">Wrong Answer</div></div>
          <div class="stat"><div class="stat-n c-tle" id="stTle">0</div><div class="stat-l">Timeout</div></div>
          <div class="stat"><div class="stat-n c-re" id="stRe">0</div><div class="stat-l">Runtime Error</div></div>
          <div class="stat"><div class="stat-n c-pe" id="stPe">0</div><div class="stat-l">Protocol Error</div></div>
          <div class="stat"><div class="stat-n c-nc" id="stNc">0</div><div class="stat-l">No Connection</div></div>
        </div>

        <div id="compileErrBox" class="alert hidden">
          <h4>Lỗi biên dịch (Compilation Error)</h4>
          <pre id="compileErrText"></pre>
        </div>
        <div id="sysErrBox" class="alert hidden">
          <h4>Lỗi hệ thống</h4>
          <pre id="sysErrText"></pre>
        </div>

        <div class="filters" id="verdictFilters">
          <button class="fbtn active" data-f="all">Tất cả</button>
          <button class="fbtn" data-f="ac">Accepted</button>
          <button class="fbtn" data-f="wa">Wrong Answer</button>
          <button class="fbtn" data-f="tle">Timeout</button>
          <button class="fbtn" data-f="re">Runtime Error</button>
          <button class="fbtn" data-f="pe">Protocol Error</button>
          <button class="fbtn" data-f="no-conn">No Connection</button>
          <button class="fbtn" id="btnToggleExpand" style="margin-left:auto">Mở rộng / Thu gọn</button>
        </div>

        <div class="tc-list" id="tcList"></div>
      </div>
    </section>
  </main>
</div>

<!-- History Modal -->
<div class="modal-backdrop hidden" id="historyModal">
  <div class="modal">
    <div class="modal-head">
      <h3 style="margin:0;font-size:16px">Lịch sử chấm bài (50 lần gần nhất)</h3>
      <button class="btn btn-sm" id="btnCloseHistory">Đóng</button>
    </div>
    <div class="modal-body" id="historyBody">Đang tải...</div>
  </div>
</div>

<script>
(function() {
  const $ = (id) => document.getElementById(id);

  let exercises = [];
  let examples = [];
  let selectedGroup = 'ALL';
  let selectedExercise = null;
  let clientMode = 'source';
  let currentFilter = 'all';
  let currentReportDir = null;
  let eventSource = null;
  let liveTests = [];
  let plannedTotal = 0;
  let isRunning = false;

  // Theme toggle
  if (localStorage.getItem('ptit-judge-theme') === 'light') document.body.classList.add('light');
  $('btnTheme').addEventListener('click', () => {
    document.body.classList.toggle('light');
    localStorage.setItem('ptit-judge-theme', document.body.classList.contains('light') ? 'light' : 'dark');
  });

  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function fmtJson(val) {
    if (val === undefined || val === null) return '';
    return typeof val === 'string' ? val : JSON.stringify(val, null, 2);
  }

  async function api(url, opts) {
    const res = await fetch(url, opts);
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || ('HTTP ' + res.status));
    return data;
  }

  async function init() {
    try {
      const [health, exList, exmList, prefs] = await Promise.all([
        api('/api/health'),
        api('/api/exercises'),
        api('/api/examples'),
        api('/api/prefs')
      ]);
      $('javaBadge').textContent = health.javaVersion || 'Java 21';
      exercises = exList;
      examples = exmList;
      renderExerciseList();
      populateExamples();

      if (prefs) {
        if (prefs.lastSourcePath) $('sourceFile').value = prefs.lastSourcePath;
        if (prefs.lastClasspath) $('classpathInput').value = prefs.lastClasspath;
        if (prefs.lastMainClass) {
          $('compiledMainClass').value = prefs.lastMainClass;
        }
        if (prefs.lastSourceRoot) $('sourceRoot').value = prefs.lastSourceRoot;
        if (prefs.lastLibDir) $('libDir').value = prefs.lastLibDir;
        if (prefs.lastTimeoutMs) $('timeoutMs').value = prefs.lastTimeoutMs;
      }

      const defaultCode = (prefs && prefs.lastQuestionCode) || 'C89DAB45';
      const found = exercises.find(e => e.code === defaultCode) || exercises[0];
      if (found) selectExercise(found.code);
    } catch (e) {
      $('exCount').textContent = 'Lỗi kết nối server: ' + e.message;
    }
  }

  function renderExerciseList() {
    const q = $('searchBox').value.trim().toLowerCase();
    const filtered = exercises.filter(e => {
      if (selectedGroup !== 'ALL' && e.group !== selectedGroup) return false;
      if (!q) return true;
      return e.code.toLowerCase().includes(q)
        || e.protocol.toLowerCase().includes(q)
        || e.protocolDisplayName.toLowerCase().includes(q)
        || e.task.toLowerCase().includes(q);
    });
    $('exCount').textContent = 'Hiển thị ' + filtered.length + ' / ' + exercises.length + ' bài tập';
    const list = $('exList');
    list.innerHTML = '';
    const frag = document.createDocumentFragment();
    for (const ex of filtered) {
      const div = document.createElement('div');
      div.className = 'ex-item' + (selectedExercise && selectedExercise.code === ex.code ? ' selected' : '');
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
    list.appendChild(frag);
  }

  async function selectExercise(code) {
    try {
      const detail = await api('/api/exercises/' + encodeURIComponent(code));
      selectedExercise = detail;
      $('selCode').textContent = detail.code;
      $('selProto').textContent = detail.protocolDisplayName + ' (' + detail.protocol + ')';
      $('selPort').textContent = 'Cổng ' + detail.defaultPort;
      $('selTask').textContent = detail.task;
      $('selTestCount').textContent = detail.testCount + ' testcase';
      $('singleTest').max = detail.testCount;
      $('fromTest').max = detail.testCount;
      $('toTest').max = detail.testCount;
      $('toTest').value = Math.min(5, detail.testCount);
      if (detail.sampleTest) {
        $('sampleInput').textContent = fmtJson(detail.sampleTest.input);
        $('sampleExpected').textContent = fmtJson(detail.sampleTest.expected);
      }
      document.querySelectorAll('.ex-item').forEach(el => {
        el.classList.toggle('selected', el.dataset.code === code);
      });
      populateExamples(code);
    } catch (e) {
      $('formError').textContent = e.message;
    }
  }

  function populateExamples(preferredCode) {
    const sel = $('exampleSelect');
    sel.innerHTML = '<option value="">-- Chọn client mẫu (tùy chọn) --</option>';
    const sorted = [...examples].sort((a, b) => {
      const am = a.code === preferredCode ? 0 : 1;
      const bm = b.code === preferredCode ? 0 : 1;
      return am - bm || a.code.localeCompare(b.code);
    });
    for (const item of sorted) {
      const opt = document.createElement('option');
      opt.value = item.path;
      opt.dataset.code = item.code;
      opt.textContent = (item.code === preferredCode ? '★ ' : '') + '[' + item.code + '] ' + item.label;
      sel.appendChild(opt);
    }
  }

  $('exampleSelect').addEventListener('change', (e) => {
    const opt = e.target.selectedOptions[0];
    if (!opt || !opt.value) return;
    $('sourceFile').value = opt.value;
    if (opt.dataset.code && (!selectedExercise || selectedExercise.code !== opt.dataset.code)) {
      selectExercise(opt.dataset.code);
    }
  });

  // Group tabs & search
  $('groupTabs').addEventListener('click', (e) => {
    const btn = e.target.closest('.gtab');
    if (!btn) return;
    selectedGroup = btn.dataset.group;
    document.querySelectorAll('.gtab').forEach(b => b.classList.toggle('active', b === btn));
    renderExerciseList();
  });
  $('searchBox').addEventListener('input', renderExerciseList);

  // Client mode tabs
  $('clientModeTabs').addEventListener('click', (e) => {
    const btn = e.target.closest('.mtab');
    if (!btn) return;
    clientMode = btn.dataset.mode;
    document.querySelectorAll('.mtab').forEach(b => b.classList.toggle('active', b === btn));
    $('panelSource').classList.toggle('hidden', clientMode !== 'source');
    $('panelCompiled').classList.toggle('hidden', clientMode !== 'compiled');
  });

  // Run mode fields
  $('runMode').addEventListener('change', () => {
    const m = $('runMode').value;
    $('fieldSingle').style.display = m === 'single' ? '' : 'none';
    $('fieldRangeFrom').style.display = m === 'range' ? '' : 'none';
    $('fieldRangeTo').style.display = m === 'range' ? '' : 'none';
  });

  // Native file/folder pickers
  async function browse(mode, inputId) {
    try {
      const res = await api('/api/browse', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ mode, initial: $(inputId).value })
      });
      if (!res.cancelled && res.path) {
        $(inputId).value = res.path;
      }
    } catch (e) {
      $('formError').textContent = e.message;
    }
  }
  $('btnBrowseSource').addEventListener('click', () => browse('file', 'sourceFile'));
  $('btnBrowseClasspath').addEventListener('click', () => browse('dir', 'classpathInput'));
  $('btnBrowseSourceRoot').addEventListener('click', () => browse('dir', 'sourceRoot'));
  $('btnBrowseLib').addEventListener('click', () => browse('dir', 'libDir'));

  function setRunning(running) {
    isRunning = running;
    $('btnRun').disabled = running;
    $('btnRunFailed').disabled = running;
    $('btnStop').classList.toggle('hidden', !running);
  }

  async function startJudge(overrideRunMode) {
    $('formError').textContent = '';
    if (!selectedExercise) {
      $('formError').textContent = 'Vui lòng chọn một bài tập ở danh sách bên trái.';
      return;
    }
    const payload = {
      questionCode: selectedExercise.code,
      clientMode,
      sourceFile: $('sourceFile').value.trim(),
      sourceRoot: $('sourceRoot').value.trim(),
      classpath: $('classpathInput').value.trim(),
      mainClass: clientMode === 'compiled' ? $('compiledMainClass').value.trim() : $('sourceMainClass').value.trim(),
      libDir: $('libDir').value.trim(),
      runMode: overrideRunMode || $('runMode').value,
      singleTest: $('singleTest').value,
      fromTest: $('fromTest').value,
      toTest: $('toTest').value,
      timeoutMs: $('timeoutMs').value,
      portOverride: $('portOverride').value.trim()
    };

    try {
      resetResultView();
      setRunning(true);
      const { jobId } = await api('/api/judge/start', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      connectStream(jobId);
    } catch (e) {
      setRunning(false);
      $('formError').textContent = e.message;
    }
  }

  function resetResultView() {
    if (eventSource) { eventSource.close(); eventSource = null; }
    liveTests = [];
    plannedTotal = 0;
    currentReportDir = null;
    $('resultEmpty').classList.add('hidden');
    $('resultContent').classList.remove('hidden');
    $('btnOpenHtml').classList.add('hidden');
    $('compileErrBox').classList.add('hidden');
    $('sysErrBox').classList.add('hidden');
    $('portNotice').classList.add('hidden');
    $('tcList').innerHTML = '';
    setChip('chipCompile', '[COMPILE] Đang chuẩn bị...', 'run');
    setChip('chipServer', '[SERVER] Chờ biên dịch...', '');
    setChip('chipProgress', '0 / 0', '');
    $('progressFill').style.width = '0%';
    $('resScore').textContent = '0.00';
    $('resSub').textContent = 'Đang khởi chạy...';
    setFinalBadge('ĐANG CHẤM', 'vb-run');
    updateStats();
  }

  function setChip(id, text, cls) {
    const el = $(id);
    el.textContent = text;
    el.className = 'status-chip' + (cls ? ' ' + cls : '');
  }

  function setFinalBadge(text, cls) {
    const el = $('resFinalBadge');
    el.textContent = text;
    el.className = 'verdict-badge ' + cls;
  }

  function connectStream(jobId) {
    const es = new EventSource('/api/judge/stream?jobId=' + encodeURIComponent(jobId));
    eventSource = es;

    es.addEventListener('start', (e) => {
      const d = JSON.parse(e.data);
      plannedTotal = d.totalTests || 0;
      setChip('chipProgress', '0 / ' + plannedTotal, 'run');
      $('resSub').textContent = d.questionCode + ' · ' + d.serverEndpoint + ' · ' + d.clientLabel;
      if (d.portNotice) {
        $('portNotice').textContent = d.portNotice + ' Hãy chắc chắn Client cũng kết nối đúng cổng này.';
        $('portNotice').classList.remove('hidden');
      }
    });

    es.addEventListener('compile', (e) => {
      const d = JSON.parse(e.data);
      if (d.precompiled) {
        setChip('chipCompile', '[COMPILE] Đã biên dịch sẵn', 'ok');
      } else if (d.success) {
        setChip('chipCompile', '[COMPILE] SUCCESS (' + d.compileTimeMs + ' ms)', 'ok');
      } else {
        setChip('chipCompile', '[COMPILE] FAILED', 'err');
        $('compileErrText').textContent = d.diagnostics || 'Lỗi biên dịch không xác định.';
        $('compileErrBox').classList.remove('hidden');
      }
    });

    es.addEventListener('server_ready', (e) => {
      const d = JSON.parse(e.data);
      setChip('chipServer', '[SERVER] READY · ' + d.endpoint + ' (' + d.startTimeMs + ' ms)', 'ok');
    });

    es.addEventListener('server_error', (e) => {
      const d = JSON.parse(e.data);
      setChip('chipServer', '[SERVER] ERROR', 'err');
      $('sysErrText').textContent = d.message;
      $('sysErrBox').classList.remove('hidden');
    });

    es.addEventListener('test', (e) => {
      const tr = JSON.parse(e.data);
      liveTests.push(tr);
      appendTestCard(tr);
      updateStats();
    });

    es.addEventListener('done', (e) => {
      const summary = JSON.parse(e.data);
      es.close();
      eventSource = null;
      setRunning(false);
      finalizeSummary(summary);
    });

    es.addEventListener('cancelled', (e) => {
      const summary = JSON.parse(e.data);
      es.close();
      eventSource = null;
      setRunning(false);
      setFinalBadge('ĐÃ DỪNG', 'vb-fail');
      $('resSub').textContent = 'Phiên chấm đã được dừng bởi người dùng (' + liveTests.length + '/' + plannedTotal + ' testcase).';
    });

    es.addEventListener('error', (e) => {
      if (e.data) {
        const d = JSON.parse(e.data);
        $('sysErrText').textContent = d.message;
        $('sysErrBox').classList.remove('hidden');
        setFinalBadge('LỖI', 'vb-fail');
      }
      es.close();
      eventSource = null;
      setRunning(false);
    });
  }

  function finalizeSummary(summary) {
    $('resScore').textContent = Number(summary.score || 0).toFixed(2);
    const sec = ((summary.totalRuntimeMs || 0) / 1000).toFixed(2);
    $('resSub').textContent =
      (summary.passed || 0) + '/' + (summary.totalTests || 0) + ' testcase đạt · Tổng thời gian ' + sec + 's';
    const accepted = summary.finalVerdict === 'ACCEPTED';
    setFinalBadge(summary.finalVerdict || 'FAILED', accepted ? 'vb-ac' : 'vb-fail');
    $('progressFill').style.width = '100%';
    if (summary.reportDir) {
      currentReportDir = summary.reportDir;
      $('btnOpenHtml').classList.remove('hidden');
    }
    updateStats(summary);
  }

  function updateStats(summary) {
    let ac = 0, wa = 0, tle = 0, re = 0, pe = 0, nc = 0;
    for (const t of liveTests) {
      if (t.verdict === 'AC') ac++;
      else if (t.verdict === 'WA') wa++;
      else if (t.verdict === 'TLE') tle++;
      else if (t.verdict === 'RE') re++;
      else if (t.verdict === 'PE') pe++;
      else if (t.verdict === 'NO_CONNECTION') nc++;
    }
    const doneCount = liveTests.length;
    const total = plannedTotal || (summary ? summary.totalTests : doneCount);
    $('stTotal').textContent = total;
    $('stAc').textContent = ac;
    $('stWa').textContent = wa;
    $('stTle').textContent = tle;
    $('stRe').textContent = re;
    $('stPe').textContent = pe;
    $('stNc').textContent = nc;
    setChip('chipProgress', doneCount + ' / ' + total, doneCount === total && total > 0 ? 'ok' : 'run');
    if (total > 0) {
      $('progressFill').style.width = Math.round((doneCount * 100) / total) + '%';
      if (!summary) {
        $('resScore').textContent = ((ac * 100) / total).toFixed(2);
      }
    }
  }

  function verdictCss(v) {
    switch (v) {
      case 'AC': return 'ac';
      case 'WA': return 'wa';
      case 'TLE': return 'tle';
      case 'RE': return 're';
      case 'PE': return 'pe';
      case 'NO_CONNECTION': return 'no-conn';
      default: return 'ie';
    }
  }

  function appendTestCard(tr) {
    const css = tr.cssClass || verdictCss(tr.verdict);
    const details = document.createElement('details');
    details.className = 'tc-card ' + css;
    details.dataset.verdict = css;
    if (tr.verdict !== 'AC') details.open = true;
    if (currentFilter !== 'all' && currentFilter !== css) details.classList.add('hidden');

    const num = String(tr.testId).padStart(2, '0');
    let bodyHtml = '';
    bodyHtml += ioBlock('Input', fmtJson(tr.input), '');
    bodyHtml += ioBlock('Expected', fmtJson(tr.expected), '');
    if (tr.submitted !== undefined && tr.submitted !== null) {
      bodyHtml += ioBlock('Submitted', fmtJson(tr.submitted), tr.verdict === 'WA' ? 'warn' : '');
    }
    if (tr.diffDetails) bodyHtml += ioBlock('Phân tích khác biệt', tr.diffDetails, 'diff');
    if (tr.errorMessage) bodyHtml += ioBlock('Nguyên nhân lỗi', tr.errorMessage, 'warn');
    if (tr.clientStdout) bodyHtml += ioBlock('Client stdout', tr.clientStdout, '');
    if (tr.clientStderr) bodyHtml += ioBlock('Client stderr', tr.clientStderr, 'warn');

    details.innerHTML =
      '<summary>' +
        '<span class="tc-num">#' + esc(num) + '</span>' +
        '<span class="vpill vpill-' + css + '">' + esc(tr.verdictLabel || tr.verdict) + '</span>' +
        '<span class="tc-msg">' + esc(tr.errorMessage || '') + '</span>' +
        '<span class="tc-time">' + esc(tr.executionTimeMs) + ' ms</span>' +
      '</summary>' +
      '<div class="tc-body">' + bodyHtml + '</div>';
    $('tcList').appendChild(details);
  }

  function ioBlock(title, content, cls) {
    return '<div class="io-box ' + cls + '"><div class="io-lbl">' + esc(title) + '</div><pre>' + esc(content) + '</pre></div>';
  }

  // Verdict filters
  $('verdictFilters').addEventListener('click', (e) => {
    const btn = e.target.closest('.fbtn');
    if (!btn || btn.id === 'btnToggleExpand') return;
    currentFilter = btn.dataset.f;
    document.querySelectorAll('#verdictFilters .fbtn[data-f]').forEach(b => b.classList.toggle('active', b === btn));
    document.querySelectorAll('#tcList .tc-card').forEach(c => {
      c.classList.toggle('hidden', currentFilter !== 'all' && c.dataset.verdict !== currentFilter);
    });
  });

  let allExpanded = false;
  $('btnToggleExpand').addEventListener('click', () => {
    allExpanded = !allExpanded;
    document.querySelectorAll('#tcList .tc-card').forEach(c => { c.open = allExpanded; });
  });

  // Buttons
  $('btnRun').addEventListener('click', () => startJudge(null));
  $('btnRunFailed').addEventListener('click', () => startJudge('failed'));
  $('btnStop').addEventListener('click', async () => {
    await api('/api/judge/stop', { method: 'POST' }).catch(() => {});
  });
  $('btnOpenHtml').addEventListener('click', async () => {
    if (!currentReportDir) return;
    await api('/api/open-report', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ reportDir: currentReportDir })
    }).catch(e => alert(e.message));
  });

  // History modal
  $('btnHistory').addEventListener('click', async () => {
    $('historyModal').classList.remove('hidden');
    $('historyBody').textContent = 'Đang tải lịch sử...';
    try {
      const list = await api('/api/history');
      if (!list.length) {
        $('historyBody').innerHTML = '<div class="empty-state">Chưa có lịch sử chấm bài nào.</div>';
        return;
      }
      let html = '<table class="hist-tbl"><thead><tr><th>Mã bài</th><th>Thời gian</th><th>Giao thức</th><th>Đạt</th><th>Điểm</th><th>Kết quả</th><th></th></tr></thead><tbody>';
      for (const h of list) {
        const cls = h.finalVerdict === 'ACCEPTED' ? 'vpill-ac' : 'vpill-wa';
        html += '<tr>' +
          '<td><b>' + esc(h.questionCode) + '</b></td>' +
          '<td>' + esc(h.runId) + '</td>' +
          '<td>' + esc(h.protocol) + '</td>' +
          '<td>' + h.passed + '/' + h.total + '</td>' +
          '<td>' + Number(h.score).toFixed(2) + '</td>' +
          '<td><span class="vpill ' + cls + '">' + esc(h.finalVerdict) + '</span></td>' +
          '<td><button class="btn btn-sm" data-code="' + esc(h.questionCode) + '" data-run="' + esc(h.runId) + '">Xem</button></td>' +
        '</tr>';
      }
      html += '</tbody></table>';
      $('historyBody').innerHTML = html;
      $('historyBody').querySelectorAll('button[data-run]').forEach(btn => {
        btn.addEventListener('click', () => loadHistoryDetail(btn.dataset.code, btn.dataset.run));
      });
    } catch (e) {
      $('historyBody').textContent = 'Lỗi: ' + e.message;
    }
  });
  $('btnCloseHistory').addEventListener('click', () => $('historyModal').classList.add('hidden'));
  $('historyModal').addEventListener('click', (e) => {
    if (e.target === $('historyModal')) $('historyModal').classList.add('hidden');
  });

  async function loadHistoryDetail(code, runId) {
    try {
      const summary = await api('/api/history/detail?code=' + encodeURIComponent(code) + '&runId=' + encodeURIComponent(runId));
      $('historyModal').classList.add('hidden');
      resetResultView();
      plannedTotal = summary.totalTests || 0;
      setChip('chipCompile', summary.compileSuccess ? '[COMPILE] SUCCESS' : '[COMPILE] FAILED', summary.compileSuccess ? 'ok' : 'err');
      setChip('chipServer', '[SERVER] ' + (summary.serverEndpoint || ''), 'ok');
      if (!summary.compileSuccess && summary.compileDiagnostics) {
        $('compileErrText').textContent = summary.compileDiagnostics;
        $('compileErrBox').classList.remove('hidden');
      }
      for (const t of (summary.tests || [])) {
        liveTests.push(t);
        appendTestCard(t);
      }
      finalizeSummary(summary);
    } catch (e) {
      alert('Không tải được chi tiết lịch sử: ' + e.message);
    }
  }

  // Shutdown button
  $('btnShutdown').addEventListener('click', async () => {
    if (!confirm('Tắt máy chủ giao diện PTIT NetworkLab Auto Judge?')) return;
    try {
      await api('/api/shutdown', { method: 'POST' });
    } catch (e) {}
    document.body.innerHTML =
      '<div style="display:grid;place-items:center;height:100vh;text-align:center;padding:20px">' +
      '<div><h2>Đã tắt PTIT NetworkLab Auto Judge</h2>' +
      '<p style="color:#94a3b8">Bạn có thể đóng tab trình duyệt này. Để mở lại, chỉ cần nhấp đúp file <b>judge-ui.cmd</b>.</p></div></div>';
  });

  init();
})();
</script>
</body>
</html>
""";
}
