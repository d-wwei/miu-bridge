import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

/** Turn the bilingual table into Android resources, using the same JDK as the Android build. */
class GenerateStrings {
    public static void main(String[] args) throws Exception {
        var names = new HashSet<String>();
        StringBuilder[] locales = {new StringBuilder(), new StringBuilder()};
        for (String line : Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] row = line.split("\t", -1);
            if (row.length != 3 || !row[0].matches("[a-z][a-z0-9_]*") || !names.add(row[0])) {
                throw new IllegalArgumentException("Malformed or duplicate string at " + line.split("\t", 2)[0]);
            }
            for (int i = 0; i < locales.length; i++) {
                String value = row[i + 1].replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                locales[i].append("    <string name=\"").append(row[0]).append("\">")
                         .append(value).append("</string>\n");
            }
        }
        for (int i = 0; i < locales.length; i++) {
            Path directory = Path.of(args[1], i == 0 ? "values" : "values-zh");
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("strings.xml"), "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<!-- Generated from tools/strings.tsv. -->\n<resources>\n" + locales[i] + "</resources>\n");
        }
    }
}
