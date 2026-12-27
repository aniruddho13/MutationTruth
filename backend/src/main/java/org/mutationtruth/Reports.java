package org.mutationtruth;

import com.fasterxml.jackson.databind.JsonNode;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.*;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
class Reports {
  final EvidenceStore store;

  Reports(EvidenceStore store) {
    this.store = store;
  }

  @GetMapping("/{id}/{format}")
  ResponseEntity<byte[]> export(
      Principal user,
      @PathVariable long id,
      @PathVariable String format,
      @RequestParam(required = false) Long mutant,
      @RequestParam(required = false) Long compare)
      throws Exception {
    var r = store.detail(user.getName(), id);
    if (compare != null) r.set("comparison", store.run(user.getName(), compare));
    if (mutant != null) {
      var m =
          java.util.stream.StreamSupport.stream(r.withArray("mutants").spliterator(), false)
              .filter(x -> x.get("id").asLong() == mutant)
              .findFirst()
              .orElseThrow(IllegalArgumentException::new);
      r.putArray("mutants").add(m);
      var selected = r.withArray("pairs");
      for (int i = selected.size() - 1; i >= 0; i--)
        if (!selected.get(i).path("key").equals(m.get("key"))) selected.remove(i);
      r.put("scope", "Selected mutant. Summary and baseline describe the entire run.");
      r.remove("clusters");
    }
    var buf = new ByteArrayOutputStream();
    String mime =
        switch (format) {
          case "json" -> {
            store.mapper().writerWithDefaultPrettyPrinter().writeValue(buf, r);
            yield "application/json";
          }
          case "xlsx" -> {
            excel(r, buf);
            yield "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
          }
          case "pdf" -> {
            pdf(r, buf);
            yield "application/pdf";
          }
          case "csv" -> {
            var writer = new PrintWriter(buf, false, StandardCharsets.UTF_8);
            var values = tables(r).get("Execution Pairs");
            for (var row : values)
              writer.println(
                  String.join(
                      ",",
                      row.stream()
                          .map(
                              v ->
                                  "\""
                                      + String.valueOf(v)
                                          .replaceFirst("^([=+@-])", "'$1")
                                          .replace("\"", "\"\"")
                                      + "\"")
                          .toList()));
            writer.flush();
            yield "text/csv";
          }
          default -> throw new IllegalArgumentException();
        };
    store.jdbc().update("insert into reports(experiment_id,format) values(?,?)", id, format);
    return ResponseEntity.ok()
        .header("Content-Disposition", "attachment; filename=mutationtruth-" + id + "." + format)
        .contentType(MediaType.parseMediaType(mime))
        .body(buf.toByteArray());
  }

  static String v(JsonNode n, String k) {
    var x = n.path(k);
    return x.isContainerNode() ? x.toString() : x.asText("N/A");
  }

  static String op(JsonNode n) {
    String m = v(n, "mutator");
    return m.substring(m.lastIndexOf('.') + 1)
        .replace("Mutator", "")
        .replace("ConditionalsBoundary", "Boundary")
        .replace("RemoveConditional_", "Remove ");
  }

  static Object value(JsonNode x) {
    return x.isNumber() ? x.numberValue() : x.isContainerNode() ? x.toString() : x.asText("N/A");
  }

  static class Tables extends LinkedHashMap<String, List<List<Object>>> {
    void row(String name, Object... args) {
      computeIfAbsent(name, k -> new ArrayList<>()).add(List.of(args));
    }
  }

  static Tables tables(JsonNode r) {
    var t = new Tables();
    t.row("Summary", "Experiment " + r.get("id"), "Value");
    for (var k :
        List.of(
            "name",
            "state",
            "scope",
            "created",
            "config",
            "coverage",
            "build_ms",
            "pit_score",
            "comparison")) if (r.has(k)) t.row("Summary", k, value(r.get(k)));
    r.path("summary")
        .fields()
        .forEachRemaining(e -> t.row("Summary", e.getKey(), value(e.getValue())));
    t.row("Original Test Results", "JUnit method", "Result", "Time (ms)", "Exception", "Trace");
    t.row(
        "PIT Results",
        "ID",
        "Class",
        "Method",
        "Line",
        "Operator",
        "PIT status",
        "Killing test",
        "Tests");
    t.row(
        "Mutant Details",
        "ID",
        "Descriptor",
        "Indexes",
        "Change",
        "PIT identifier key",
        "Original SHA-256",
        "Mutant SHA-256");
    t.row(
        "Execution Pairs",
        "Mutant key",
        "JUnit method",
        "Iteration",
        "First",
        "Original",
        "Mutant",
        "Cell",
        "Original ms",
        "Mutant ms",
        "Original UTC",
        "Mutant UTC");
    t.row(
        "Failure Evidence",
        "Key",
        "Iteration",
        "Variant",
        "Exception",
        "Message",
        "Fingerprint",
        "Expected",
        "Actual",
        "Trace");
    t.row("Flaky Tests", "ID", "Test", "Baseline varies", "Failure %", "SD (ms)");
    t.row(
        "Statistical Analysis",
        "ID",
        "A",
        "B",
        "C",
        "D",
        "Excluded",
        "Original %",
        "Mutant %",
        "Difference (pp)",
        "A interval (%)",
        "Exact p",
        "Adjusted p",
        "Overhead %");
    t.row(
        "Experimental Ground Truth",
        "Key",
        "Iteration",
        "Seed",
        "Injected condition",
        "Causal truth");
    t.row("Final Assessments", "ID", "Status", "Interpretation");
    for (var x : r.path("tests"))
      t.row(
          "Original Test Results",
          v(x, "test"),
          v(x, "outcome"),
          x.path("duration").asInt(),
          v(x, "exception"),
          v(x, "trace"));
    for (var m : r.path("mutants")) {
      int id = m.get("id").asInt();
      var a = m.path("analysis");
      var c = a.path("cells");
      t.row(
          "PIT Results",
          id,
          v(m, "mutatedClass"),
          v(m, "mutatedMethod"),
          m.get("line").asInt(),
          op(m),
          v(m, "status"),
          v(m, "killingTest"),
          m.get("numberOfTestsRun").asInt());
      t.row(
          "Mutant Details",
          id,
          v(m, "methodDescription"),
          v(m, "indexes"),
          v(m, "description"),
          v(m, "key"),
          v(m, "originalHash"),
          v(m, "mutantHash"));
      if (a.path("n").asInt() > 0)
        t.row(
            "Flaky Tests",
            id,
            v(m, "test"),
            v(a, "flaky"),
            value(a.path("originalRate")),
            value(a.path("originalSD")));
      t.row(
          "Statistical Analysis",
          id,
          value(c.path("A")),
          value(c.path("B")),
          value(c.path("C")),
          value(c.path("D")),
          value(c.path("X")),
          value(a.path("originalRate")),
          value(a.path("mutantRate")),
          value(a.path("difference")),
          v(a, "onlyCI"),
          value(a.path("pValue")),
          value(a.path("adjustedP")),
          value(a.path("overhead")));
      t.row("Final Assessments", id, v(a, "classification"), v(a, "reason"));
    }
    for (var p : r.path("pairs")) {
      var o = p.get("original");
      var m = p.get("mutant");
      int i = p.get("iteration").asInt();
      t.row(
          "Execution Pairs",
          v(p, "key"),
          v(p, "test"),
          i,
          !p.hasNonNull("original_first")
              ? "N/A"
              : p.path("original_first").asBoolean() ? "Original" : "Mutant",
          v(o, "outcome"),
          v(m, "outcome"),
          v(p, "cell"),
          o.get("wallMs").asInt(),
          m.get("wallMs").asInt(),
          v(o, "timestamp"),
          v(m, "timestamp"));
      t.row(
          "Experimental Ground Truth",
          v(p, "key"),
          i,
          value(r.path("config").path("seed")),
          v(p, "condition"),
          "Not independently labelled");
      for (var side : List.of("original", "mutant")) {
        var x = p.get(side);
        if (x.has("exception"))
          t.row(
              "Failure Evidence",
              v(p, "key"),
              i,
              side,
              v(x, "exception"),
              v(x, "message"),
              v(x.path("fingerprint"), "hash"),
              v(x, "expected"),
              v(x, "actual"),
              v(x, "trace"));
      }
    }
    return t;
  }

  static void excel(JsonNode r, OutputStream out) throws Exception {
    try (var book = new XSSFWorkbook()) {
      var header = book.createCellStyle();
      var font = book.createFont();
      font.setBold(true);
      font.setColor(IndexedColors.WHITE.getIndex());
      header.setFont(font);
      header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
      header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
      for (var entry : tables(r).entrySet()) {
        var sheet = book.createSheet(entry.getKey());
        sheet.createFreezePane(1, 1);
        int i = 0;
        for (var data : entry.getValue()) {
          var row = sheet.createRow(i++);
          for (int col = 0; col < data.size(); col++) {
            var cell = row.createCell(col);
            var x = data.get(col);
            if (x instanceof Number n) cell.setCellValue(n.doubleValue());
            else
              cell.setCellValue(x.toString().substring(0, Math.min(32000, x.toString().length())));
            if (i == 1) cell.setCellStyle(header);
            int width = Math.min(72, Math.max(14, x.toString().length() + 4)) * 256;
            if (sheet.getColumnWidth(col) < width) sheet.setColumnWidth(col, width);
          }
        }
        sheet.setAutoFilter(
            new CellRangeAddress(0, i - 1, 0, entry.getValue().getFirst().size() - 1));
      }
      book.write(out);
    }
  }

  static final Color ink = new Color(19, 36, 68), blue = new Color(24, 91, 186);

  static com.lowagie.text.Font face(int size, boolean bold, Color c) {
    return FontFactory.getFont(FontFactory.HELVETICA, size, bold ? 1 : 0, c);
  }

  static void para(Document doc, String text, int size) throws Exception {
    var p = new Paragraph(text, face(size, size > 11, size > 11 ? blue : ink));
    p.setSpacingAfter(10);
    p.setLeading(size * 1.35f);
    doc.add(p);
  }

  static PdfPTable table(String... head) {
    var t = new PdfPTable(head.length);
    t.setWidthPercentage(100);
    t.setHeaderRows(1);
    for (var h : head) {
      var c = new PdfPCell(new Phrase(h, face(9, true, Color.WHITE)));
      c.setBackgroundColor(ink);
      c.setPadding(6);
      t.addCell(c);
    }
    t.getDefaultCell().setPadding(5);
    t.getDefaultCell().setBorderColor(new Color(208, 222, 236));
    t.setSpacingAfter(12);
    return t;
  }

  static void row(PdfPTable t, String... data) {
    for (var x : data) t.addCell(new Phrase(x, face(9, false, ink)));
  }

  static void pdf(JsonNode r, OutputStream out) throws Exception {
    var d = new Document(PageSize.A4, 44, 44, 60, 56);
    var w = PdfWriter.getInstance(d, out);
    w.setPageEvent(
        new PdfPageEventHelper() {
          public void onEndPage(PdfWriter w, Document doc) {
            ColumnText.showTextAligned(
                w.getDirectContent(),
                0,
                new Phrase(
                    "MUTATIONTRUTH     /     EXPERIMENT  " + r.get("id"), face(9, true, blue)),
                44,
                804,
                0);
            ColumnText.showTextAligned(
                w.getDirectContent(),
                0,
                new Phrase(
                    "Aniruddho Saha     /     Daffodil International University                    "
                        + "             Evidence report     /     "
                        + w.getPageNumber(),
                    face(9, false, ink)),
                44,
                29,
                0);
          }
        });
    d.open();
    para(d, "MutationTruth", 32);
    para(d, v(r, "name") + "   /   " + v(r, "state"), 18);
    para(
        d,
        "Controlled test re-execution examines whether a PIT kill can be reproduced under matched"
            + " conditions. Each observation runs in a fresh Java 21 JVM with bytecode"
            + " verification.",
        11);
    var cfg = r.path("config");
    var s = r.path("summary");
    para(
        d,
        "PIT 1.17.4    /    JUnit 5.11.4    /    "
            + v(r, "created")
            + "\nMode "
            + v(cfg, "mode")
            + "   /   Seed "
            + v(cfg, "seed")
            + "   /   Repetitions "
            + v(cfg, "repetitions")
            + "\nOriginal tests "
            + r.path("tests").size()
            + "   /   Covered lines "
            + v(r.path("coverage"), "covered")
            + "   /   Missed "
            + v(r.path("coverage"), "missed")
            + "   /   Build and PIT "
            + v(r, "build_ms")
            + " ms",
        10);
    if (r.has("scope")) para(d, v(r, "scope"), 10);
    var totals = table("Measure", "Run value", "Population");
    row(totals, "PIT mutation coverage (%)", v(r, "pit_score"), "All PIT mutants");
    row(totals, "Observed kills (%)", v(s, "observed"), "Killed + survived");
    row(totals, "Strongly supported (%)", v(s, "supported"), "Killed + survived");
    row(totals, "Kill reliability (%)", v(s, "reliability"), "Conclusive PIT kills");
    row(totals, "Suspected false kills (%)", v(s, "suspected"), "Conclusive PIT kills");
    row(totals, "Replay coverage (%)", v(s, "replayCoverage"), "PIT kills");
    d.add(totals);
    para(d, "Observed and supported kills", 14);
    for (var key : List.of("observed", "supported")) {
      para(d, key + "   " + v(s, key) + (s.path(key).isNumber() ? "%" : ""), 10);
      var line =
          new com.lowagie.text.pdf.draw.LineSeparator(
              7,
              Math.max(.01f, (float) s.path(key).asDouble()),
              key.equals("observed") ? blue : new Color(8, 153, 139),
              0,
              4);
      if (s.path(key).asDouble() > 0) d.add(line);
    }
    para(
        d,
        "N/A means missing evidence or a zero denominator. Cluster similarity and p-values cannot"
            + " establish causation. Dependence between trials can narrow intervals artificially."
            + " Findings from synthetic conditions need independent replication.",
        10);
    if (r.has("comparison"))
      para(
          d,
          "Comparison with run "
              + r.at("/comparison/id")
              + "   /   observed "
              + v(r.at("/comparison/summary"), "observed")
              + "%   /   supported "
              + v(r.at("/comparison/summary"), "supported")
              + "%",
          11);
    d.newPage();
    para(d, "Baseline and mutation population", 20);
    var tests = table("Test", "Outcome", "Time (ms)");
    tests.setWidths(new float[] {3, 1, 1});
    for (var x : r.path("tests")) row(tests, v(x, "test"), v(x, "outcome"), v(x, "duration"));
    d.add(tests);
    var pop = table("ID / method", "Operator", "PIT", "Assessment");
    pop.setWidths(new float[] {2, 3, 1.5f, 4});
    for (var m : r.path("mutants"))
      row(
          pop,
          v(m, "id") + " / " + v(m, "mutatedMethod"),
          op(m),
          v(m, "status"),
          v(m.path("analysis"), "classification"));
    d.add(pop);
    for (var m : r.path("mutants")) {
      var a = m.path("analysis");
      if (!a.has("cells") || a.path("n").asInt() + a.at("/cells/X").asInt() == 0) continue;
      d.newPage();
      para(d, "Mutant " + v(m, "id") + "   /   " + v(m, "mutatedMethod"), 20);
      para(d, v(m, "description") + " at line " + v(m, "line") + "   /   " + v(m, "test"), 11);
      para(d, v(a, "classification"), 14);
      para(d, v(a, "reason"), 11);
      para(
          d,
          "Original failures "
              + v(a, "originalRate")
              + "%   /   Mutant failures "
              + v(a, "mutantRate")
              + "%   /   Baseline varies "
              + v(a, "flaky")
              + "\nMutant-only 95% Wilson interval (%) "
              + v(a, "onlyCI")
              + "   /   Exact paired p "
              + v(a, "pValue")
              + "\nShared fingerprints "
              + v(a, "shared")
              + "   /   Overhead vs first pair "
              + v(a, "overhead")
              + "%",
          10);
      var pairs = table("Trial", "Condition", "Original", "Mutant", "Cell", "Signature");
      for (var p : r.path("pairs"))
        if (p.get("key").equals(m.get("key")))
          row(
              pairs,
              v(p, "iteration"),
              v(p, "condition"),
              v(p.get("original"), "outcome"),
              v(p.get("mutant"), "outcome"),
              v(p, "cell"),
              p.at("/mutant/fingerprint/hash")
                  .asText("N/A")
                  .substring(
                      0, Math.min(10, p.at("/mutant/fingerprint/hash").asText("N/A").length())));
      d.add(pairs);
      para(
          d,
          "A = mutant only failed. B = both failed. C = both passed. D = original only failed. X ="
              + " excluded. Review complete signatures and stacks in the JSON evidence.",
          10);
    }
    d.close();
  }
}
