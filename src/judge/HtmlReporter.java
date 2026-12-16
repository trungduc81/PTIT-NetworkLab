package judge;

import java.util.Locale;
import java.util.Map;

/**
 * Generates a self-contained, offline HTML report with zero external CDN dependencies.
 * All user/client output and testcase values are HTML-escaped to prevent XSS.
 */
public final class HtmlReporter {
  private HtmlReporter() {}

  public static String generate(JudgeResult result) {
    Map<Verdict, Integer> counts = result.verdictCounts();
    double passPct = result.totalTests() == 0 ? 0.0 : (result.passedCount() * 100.0) / result.totalTests();
    String verdictClass = result.isAccepted() ? "badge-ac" : "badge-fail";

    StringBuilder sb = new StringBuilder(16384);
    sb.append("<!DOCTYPE html>\n<html lang=\"vi\">\n<head>\n");
    sb.append("<meta charset=\"UTF-8\">\n");
    sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    sb.append("<title>PTIT NetworkLab Judge - ").append(escape(result.questionCode())).append("</title>\n");
    sb.append("<style>\n");
    sb.append(CSS);
    sb.append("</style>\n</head>\n<body>\n<div class=\"container\">\n");

    // Header
    sb.append("<header class=\"header\">\n");
    sb.append("  <div>\n");
    sb.append("    <div class=\"brand\">PTIT NETWORK LAB · AUTO JUDGE</div>\n");
    sb.append("    <h1>").append(escape(result.questionCode())).append(" <span class=\"proto\">")
        .append(escape(result.protocolDisplayName())).append("</span></h1>\n");
    sb.append("    <p class=\"task\">").append(escape(result.task())).append("</p>\n");
    sb.append("  </div>\n");
    sb.append("  <div class=\"score-box\">\n");
    sb.append("    <div class=\"badge ").append(verdictClass).append("\">")
        .append(escape(result.finalVerdictLabel())).append("</div>\n");
    sb.append(String.format(Locale.ROOT, "    <div class=\"score\">%.2f<span>/100</span></div>\n", result.score()));
    sb.append("    <div class=\"sub\">").append(result.passedCount()).append("/")
        .append(result.totalTests()).append(" passed · ")
        .append(String.format(Locale.ROOT, "%.2fs", result.totalRuntimeMs() / 1000.0))
        .append("</div>\n");
    sb.append("  </div>\n");
    sb.append("</header>\n");

    // Progress bar
    sb.append("<div class=\"progress-wrap\">\n");
    sb.append(String.format(Locale.ROOT, "  <div class=\"progress-bar\" style=\"width:%.2f%%\"></div>\n", passPct));
    sb.append("</div>\n");

    // Meta bar
    sb.append("<section class=\"meta-grid\">\n");
    appendMeta(sb, "Client", result.clientLabel());
    appendMeta(sb, "Server", result.serverEndpoint());
    appendMeta(sb, "Language", result.javaVersion());
    appendMeta(sb, "Time Limit", result.timeoutMs() + " ms");
    appendMeta(sb, "Compile Time", result.compileTimeMs() + " ms");
    appendMeta(sb, "Started", result.startedAt().toString());
    sb.append("</section>\n");

    // Stat cards
    sb.append("<section class=\"stats\">\n");
    appendStat(sb, "Total", result.totalTests(), "stat-all");
    appendStat(sb, "Accepted", counts.get(Verdict.AC), "stat-ac");
    appendStat(sb, "Wrong Answer", counts.get(Verdict.WA), "stat-wa");
    appendStat(sb, "Timeout", counts.get(Verdict.TLE), "stat-tle");
    appendStat(sb, "Runtime Error", counts.get(Verdict.RE), "stat-re");
    appendStat(sb, "Protocol Error", counts.get(Verdict.PE), "stat-pe");
    if (counts.get(Verdict.NO_CONNECTION) > 0) {
      appendStat(sb, "No Connection", counts.get(Verdict.NO_CONNECTION), "stat-no-conn");
    }
    sb.append("</section>\n");

    if (!result.compileSuccess()) {
      sb.append("<section class=\"alert-box\">\n");
      sb.append("  <h2>Compilation Error</h2>\n");
      sb.append("  <pre>").append(escape(result.compileDiagnostics())).append("</pre>\n");
      sb.append("</section>\n");
    } else if (result.systemError() != null) {
      sb.append("<section class=\"alert-box\">\n");
      sb.append("  <h2>Internal Error</h2>\n");
      sb.append("  <pre>").append(escape(result.systemError())).append("</pre>\n");
      sb.append("</section>\n");
    } else {
      // Filter bar
      sb.append("<section class=\"filters\" id=\"filters\">\n");
      sb.append("  <button class=\"filter active\" data-filter=\"all\">All (").append(result.totalTests()).append(")</button>\n");
      sb.append("  <button class=\"filter\" data-filter=\"ac\">Accepted (").append(counts.get(Verdict.AC)).append(")</button>\n");
      sb.append("  <button class=\"filter\" data-filter=\"wa\">Wrong Answer (").append(counts.get(Verdict.WA)).append(")</button>\n");
      sb.append("  <button class=\"filter\" data-filter=\"re\">Runtime Error (").append(counts.get(Verdict.RE)).append(")</button>\n");
      sb.append("  <button class=\"filter\" data-filter=\"tle\">Timeout (").append(counts.get(Verdict.TLE)).append(")</button>\n");
      sb.append("  <button class=\"filter\" data-filter=\"pe\">Protocol Error (").append(counts.get(Verdict.PE)).append(")</button>\n");
      if (counts.get(Verdict.NO_CONNECTION) > 0) {
        sb.append("  <button class=\"filter\" data-filter=\"no-conn\">No Connection (").append(counts.get(Verdict.NO_CONNECTION)).append(")</button>\n");
      }
      sb.append("  <button class=\"filter-toggle\" id=\"toggleAll\">Expand / Collapse All</button>\n");
      sb.append("</section>\n");

      // Testcase list
      sb.append("<section class=\"test-list\" id=\"testList\">\n");
      for (TestResult tr : result.results()) {
        String css = tr.verdict().cssClass();
        boolean defaultOpen = tr.verdict() != Verdict.AC;
        sb.append("  <details class=\"test-card ").append(css).append("\" data-verdict=\"")
            .append(css).append("\"").append(defaultOpen ? " open" : "").append(">\n");
        sb.append("    <summary>\n");
        sb.append("      <span class=\"tc-id\">#").append(String.format("%02d", tr.testId())).append("</span>\n");
        sb.append("      <span class=\"pill pill-").append(css).append("\">")
            .append(escape(tr.verdict().displayName())).append("</span>\n");
        sb.append("      <span class=\"tc-msg\">")
            .append(escape(tr.errorMessage() != null ? tr.errorMessage() : ""))
            .append("</span>\n");
        sb.append("      <span class=\"tc-time\">").append(tr.executionTimeMs()).append(" ms</span>\n");
        sb.append("    </summary>\n");
        sb.append("    <div class=\"tc-body\">\n");
        appendBlock(sb, "Input", ResultComparator.formatElement(tr.input()), "");
        appendBlock(sb, "Expected", ResultComparator.formatElement(tr.expected()), "");
        if (tr.submitted() != null) {
          appendBlock(sb, "Submitted", ResultComparator.formatElement(tr.submitted()),
              tr.verdict() == Verdict.WA ? "block-warn" : "");
        }
        if (tr.diffDetails() != null && !tr.diffDetails().isBlank()) {
          appendBlock(sb, "Difference Analysis", tr.diffDetails(), "block-diff");
        }
        if (tr.errorMessage() != null && !tr.errorMessage().isBlank()) {
          appendBlock(sb, "Error", tr.errorMessage(), "block-err");
        }
        if (tr.clientStdout() != null && !tr.clientStdout().isBlank()) {
          appendBlock(sb, "Client stdout", tr.clientStdout(), "");
        }
        if (tr.clientStderr() != null && !tr.clientStderr().isBlank()) {
          appendBlock(sb, "Client stderr", tr.clientStderr(), "block-err");
        }
        sb.append("    </div>\n");
        sb.append("  </details>\n");
      }
      sb.append("</section>\n");
    }

    sb.append("<footer class=\"footer\">Generated offline by PTIT NetworkLab Auto Judge</footer>\n");
    sb.append("</div>\n<script>\n");
    sb.append(JS);
    sb.append("</script>\n</body>\n</html>\n");
    return sb.toString();
  }

  private static void appendMeta(StringBuilder sb, String label, String value) {
    sb.append("  <div class=\"meta-item\"><span class=\"meta-label\">")
        .append(escape(label)).append("</span><span class=\"meta-val\">")
        .append(escape(value)).append("</span></div>\n");
  }

  private static void appendStat(StringBuilder sb, String label, int val, String cls) {
    sb.append("  <div class=\"stat ").append(cls).append("\"><div class=\"stat-num\">")
        .append(val).append("</div><div class=\"stat-lbl\">").append(escape(label))
        .append("</div></div>\n");
  }

  private static void appendBlock(StringBuilder sb, String title, String content, String extraCls) {
    sb.append("      <div class=\"io-block ").append(extraCls).append("\">\n");
    sb.append("        <div class=\"io-title\">").append(escape(title)).append("</div>\n");
    sb.append("        <pre>").append(escape(content)).append("</pre>\n");
    sb.append("      </div>\n");
  }

  public static String escape(String text) {
    if (text == null) return "";
    StringBuilder out = new StringBuilder(text.length() + 16);
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      switch (c) {
        case '&' -> out.append("&amp;");
        case '<' -> out.append("&lt;");
        case '>' -> out.append("&gt;");
        case '"' -> out.append("&quot;");
        case '\'' -> out.append("&#39;");
        default -> out.append(c);
      }
    }
    return out.toString();
  }

  private static final String CSS =
      """
      :root {
        --bg: #0f172a; --card: #1e293b; --card2: #0b1220; --border: #334155;
        --text: #e2e8f0; --muted: #94a3b8; --ac: #22c55e; --wa: #ef4444;
        --tle: #eab308; --re: #c084fc; --pe: #f97316; --nc: #38bdf8; --accent: #60a5fa;
      }
      * { box-sizing: border-box; }
      body { margin: 0; font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif; background: var(--bg); color: var(--text); line-height: 1.5; }
      .container { max-width: 1080px; margin: 0 auto; padding: 28px 20px 48px; }
      .header { display: flex; justify-content: space-between; align-items: flex-start; gap: 20px; flex-wrap: wrap; background: var(--card); border: 1px solid var(--border); border-radius: 14px; padding: 22px 24px; }
      .brand { font-size: 12px; letter-spacing: 1.4px; color: var(--accent); font-weight: 700; }
      h1 { margin: 6px 0 6px; font-size: 26px; display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
      .proto { font-size: 13px; background: #0f172a; border: 1px solid var(--border); padding: 3px 10px; border-radius: 999px; color: var(--muted); font-weight: 500; }
      .task { margin: 0; color: var(--muted); max-width: 680px; font-size: 14px; }
      .score-box { text-align: right; min-width: 165px; }
      .badge { display: inline-block; padding: 4px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; letter-spacing: 0.6px; }
      .badge-ac { background: rgba(34,197,94,0.18); color: var(--ac); border: 1px solid rgba(34,197,94,0.45); }
      .badge-fail { background: rgba(239,68,68,0.18); color: var(--wa); border: 1px solid rgba(239,68,68,0.45); }
      .score { font-size: 32px; font-weight: 800; margin-top: 6px; }
      .score span { font-size: 15px; color: var(--muted); font-weight: 500; }
      .sub { font-size: 13px; color: var(--muted); }
      .progress-wrap { height: 10px; background: #1e293b; border-radius: 999px; overflow: hidden; margin: 16px 0; border: 1px solid var(--border); }
      .progress-bar { height: 100%; background: linear-gradient(90deg, #22c55e, #4ade80); transition: width 0.3s ease; }
      .meta-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 10px; margin-bottom: 16px; }
      .meta-item { background: var(--card); border: 1px solid var(--border); border-radius: 10px; padding: 10px 14px; }
      .meta-label { display: block; font-size: 11px; text-transform: uppercase; letter-spacing: 0.8px; color: var(--muted); }
      .meta-val { font-size: 13px; font-weight: 600; word-break: break-all; }
      .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: 10px; margin-bottom: 18px; }
      .stat { background: var(--card); border: 1px solid var(--border); border-radius: 10px; padding: 12px; text-align: center; }
      .stat-num { font-size: 24px; font-weight: 800; }
      .stat-lbl { font-size: 12px; color: var(--muted); }
      .stat-ac .stat-num { color: var(--ac); }
      .stat-wa .stat-num { color: var(--wa); }
      .stat-tle .stat-num { color: var(--tle); }
      .stat-re .stat-num { color: var(--re); }
      .stat-pe .stat-num { color: var(--pe); }
      .stat-no-conn .stat-num { color: var(--nc); }
      .filters { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; align-items: center; }
      .filter, .filter-toggle { background: var(--card); color: var(--text); border: 1px solid var(--border); border-radius: 8px; padding: 7px 12px; cursor: pointer; font-size: 13px; }
      .filter.active { background: var(--accent); color: #0f172a; border-color: var(--accent); font-weight: 700; }
      .filter-toggle { margin-left: auto; color: var(--muted); }
      .test-list { display: flex; flex-direction: column; gap: 10px; }
      .test-card { background: var(--card); border: 1px solid var(--border); border-left: 4px solid var(--border); border-radius: 10px; overflow: hidden; }
      .test-card.ac { border-left-color: var(--ac); }
      .test-card.wa { border-left-color: var(--wa); }
      .test-card.tle { border-left-color: var(--tle); }
      .test-card.re { border-left-color: var(--re); }
      .test-card.pe { border-left-color: var(--pe); }
      .test-card.no-conn { border-left-color: var(--nc); }
      .test-card summary { list-style: none; display: flex; align-items: center; gap: 12px; padding: 12px 16px; cursor: pointer; user-select: none; }
      .test-card summary::-webkit-details-marker { display: none; }
      .tc-id { font-family: ui-monospace, Consolas, monospace; font-weight: 700; min-width: 36px; }
      .pill { font-size: 12px; font-weight: 700; padding: 2px 10px; border-radius: 999px; white-space: nowrap; }
      .pill-ac { background: rgba(34,197,94,0.16); color: var(--ac); }
      .pill-wa { background: rgba(239,68,68,0.16); color: var(--wa); }
      .pill-tle { background: rgba(234,179,8,0.16); color: var(--tle); }
      .pill-re { background: rgba(192,132,252,0.16); color: var(--re); }
      .pill-pe { background: rgba(249,115,22,0.16); color: var(--pe); }
      .pill-no-conn { background: rgba(56,189,248,0.16); color: var(--nc); }
      .pill-ie { background: rgba(239,68,68,0.25); color: #fecaca; }
      .tc-msg { color: var(--muted); font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; }
      .tc-time { font-family: ui-monospace, Consolas, monospace; font-size: 13px; color: var(--muted); }
      .tc-body { padding: 0 16px 16px; display: grid; gap: 10px; border-top: 1px solid rgba(51,65,85,0.6); padding-top: 12px; }
      .io-block { background: var(--card2); border: 1px solid var(--border); border-radius: 8px; padding: 10px 12px; }
      .io-block.block-warn { border-color: rgba(239,68,68,0.5); }
      .io-block.block-diff { border-color: rgba(234,179,8,0.5); }
      .io-block.block-err { border-color: rgba(249,115,22,0.5); }
      .io-title { font-size: 11px; text-transform: uppercase; letter-spacing: 0.7px; color: var(--muted); margin-bottom: 4px; font-weight: 700; }
      pre { margin: 0; font-family: ui-monospace, Consolas, 'Courier New', monospace; font-size: 13px; white-space: pre-wrap; word-break: break-word; }
      .alert-box { background: rgba(239,68,68,0.1); border: 1px solid rgba(239,68,68,0.5); border-radius: 12px; padding: 18px; margin-top: 16px; }
      .alert-box h2 { margin: 0 0 10px; color: var(--wa); font-size: 18px; }
      .footer { text-align: center; margin-top: 28px; color: var(--muted); font-size: 12px; }
      .hidden { display: none !important; }
      """;

  private static final String JS =
      """
      (function() {
        var buttons = document.querySelectorAll('#filters .filter');
        var cards = document.querySelectorAll('#testList .test-card');
        buttons.forEach(function(btn) {
          btn.addEventListener('click', function() {
            buttons.forEach(function(b) { b.classList.remove('active'); });
            btn.classList.add('active');
            var f = btn.getAttribute('data-filter');
            cards.forEach(function(c) {
              var v = c.getAttribute('data-verdict');
              if (f === 'all' || v === f) c.classList.remove('hidden');
              else c.classList.add('hidden');
            });
          });
        });
        var toggle = document.getElementById('toggleAll');
        if (toggle) {
          var expanded = false;
          toggle.addEventListener('click', function() {
            expanded = !expanded;
            cards.forEach(function(c) { c.open = expanded; });
          });
        }
      })();
      """;
}
