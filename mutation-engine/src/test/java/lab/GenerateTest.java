package lab;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

class GenerateTest {
  Element xml(String indexes) throws Exception {
    return DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(
            new ByteArrayInputStream(
                ("<mutation><mutatedClass>a.B</mutatedClass><mutatedMethod>go</mutatedMethod><methodDescription>(I)Z</methodDescription><mutator>op</mutator>"
                        + indexes
                        + "</mutation>")
                    .getBytes()))
        .getDocumentElement();
  }

  @Test
  void preservesIdentity() throws Exception {
    var id = Generate.identifier(xml("<index>4</index><index>7</index>"));
    assertEquals(java.util.List.of(4, 7), id.getIndexes());
    assertEquals("op", id.getMutator());
    assertEquals("(I)Z", id.getLocation().getMethodDesc());
  }

  @Test
  void rejectsMissingIndex() {
    assertThrows(IllegalArgumentException.class, () -> Generate.identifier(xml("")));
  }

  @Test
  void digestChanges() {
    assertNotEquals(Witness.digest(new byte[] {1}), Witness.digest(new byte[] {2}));
  }
}
