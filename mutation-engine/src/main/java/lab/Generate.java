package lab;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javaparser.StaticJavaParser;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.pitest.classinfo.ClassName;
import org.pitest.mutationtest.EngineArguments;
import org.pitest.mutationtest.engine.*;
import org.pitest.mutationtest.engine.gregor.config.GregorEngineFactory;
import org.w3c.dom.*;

/** Adapter for PIT 1.17.4. Retain every XML result even if regeneration fails. */
public class Generate {
  static String field(Element m, String key) {
    return m.getElementsByTagName(key).item(0).getTextContent();
  }

  static MutationIdentifier identifier(Element m) {
    var loc =
        Location.location(
            ClassName.fromString(field(m, "mutatedClass")),
            field(m, "mutatedMethod"),
            field(m, "methodDescription"));
    var indexes = m.getElementsByTagName("index");
    if (indexes.getLength() == 0) throw new IllegalArgumentException("Missing PIT index");
    return new MutationIdentifier(
        loc,
        IntStream.range(0, indexes.getLength())
            .mapToObj(i -> Integer.valueOf(indexes.item(i).getTextContent()))
            .toList(),
        field(m, "mutator"));
  }

  static Optional<byte[]> bytes(String type) {
    String path = type.replace('.', '/') + ".class";
    try (var stream = Generate.class.getResourceAsStream("/" + path)) {
      return stream == null ? Optional.empty() : Optional.of(stream.readAllBytes());
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  public static void main(String[] args) throws Exception {
    var factory = DocumentBuilderFactory.newInstance();
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    var xml = factory.newDocumentBuilder().parse("target/pit-reports/mutations.xml");
    var list = xml.getElementsByTagName("mutation");
    var engine =
        new GregorEngineFactory()
            .createEngine(
                EngineArguments.arguments().withMutators(Arrays.asList(args[0].split(","))))
            .createMutator(Generate::bytes);
    var results = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < list.getLength(); i++) {
      Element m = (Element) list.item(i);
      var id = identifier(m);
      var row = new LinkedHashMap<String, Object>();
      for (String key :
          List.of(
              "sourceFile",
              "mutatedClass",
              "mutatedMethod",
              "methodDescription",
              "mutator",
              "description",
              "killingTest")) row.put(key, field(m, key));
      for (String key : List.of("detected", "status", "numberOfTestsRun"))
        row.put(key, m.getAttribute(key));
      int line = Integer.parseInt(field(m, "lineNumber"));
      row.put("line", line);
      row.put("indexes", id.getIndexes());
      String key = Witness.digest(id.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
      row.put("key", key);
      String name = id.getClassName().asInternalName();
      var original = bytes(name).orElseThrow();
      row.put("originalHash", Witness.digest(original));
      var source = Path.of("src/main/java").resolve(name.split("\\$")[0] + ".java");
      if (Files.isRegularFile(source)) {
        var unit = StaticJavaParser.parse(source);
        row.put("source", unit.getTokenRange().orElseThrow().toString());
      }
      try {
        var mutant = engine.getMutation(id);
        var details = mutant.getDetails();
        if (!id.equals(details.getId())
            || details.getLineNumber() != line
            || !details.getDescription().equals(field(m, "description"))
            || Arrays.equals(original, mutant.getBytes()))
          throw new IllegalStateException("Mutation mismatch");
        Path file = Path.of("variants", key, name + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, mutant.getBytes());
        row.put("mutantHash", Witness.digest(mutant.getBytes()));
      } catch (RuntimeException e) {
        row.put("replayError", e.getClass().getSimpleName());
      }
      results.add(row);
    }
    new ObjectMapper().writeValue(Path.of("manifest.json").toFile(), results);
  }
}
