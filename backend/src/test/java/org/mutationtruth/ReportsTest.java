package org.mutationtruth;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ReportsTest {
  @Test
  void sameNameDoesNotDoubleCount() {
    var json = new ObjectMapper();
    var pop = json.createArrayNode();
    var summary = json.createObjectNode();
    pop.addObject().put("status", "NO_COVERAGE").put("classification", "NO_COVERAGE");
    pop.addObject().put("status", "KILLED").put("classification", "INCONCLUSIVE");
    Jobs.addCounts(summary, pop);
    assertEquals(1, summary.path("NO_COVERAGE").asInt());
    assertEquals(1, summary.path("INCONCLUSIVE").asInt());
  }

  @Test
  void preservesPairsAndUnknowns() throws Exception {
    var run =
        new ObjectMapper()
            .readTree(
                """
{"id":42,"summary":{"observed":null},"pairs":[{"iteration":1,"key":"id","cell":"A","original":{"outcome":"PASS","wallMs":87},"mutant":{"outcome":"FAIL","wallMs":79}}]}
""");
    var os = new ByteArrayOutputStream();
    Reports.excel(run, os);
    try (var b = new XSSFWorkbook(new ByteArrayInputStream(os.toByteArray()))) {
      assertEquals(10, b.getNumberOfSheets());
      assertEquals("N/A", b.getSheet("Summary").getRow(1).getCell(1).getStringCellValue());
      assertEquals("A", b.getSheet("Execution Pairs").getRow(1).getCell(6).getStringCellValue());
    }
  }

  @Test
  void passwordsAreSalted() {
    var e = new Auth(null).encoder;
    String a = e.encode("synthetic test");
    assertNotEquals(a, e.encode("synthetic test"));
    assertTrue(e.matches("synthetic test", a));
  }
}
