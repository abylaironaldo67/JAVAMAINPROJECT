import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Runs every tests/input/input_N.md through the converter and compares the result
 * with tests/output/output_N.html.
 *
 * Usage: java TestRunner [testsFolder]   (default folder: "tests")
 */
public class TestRunner {

    public static void main(String[] args) throws IOException {
        Path testsDir = Paths.get(args.length > 0 ? args[0] : "tests");
        List<Path> inputs = findInputFiles(testsDir.resolve("input"));
        if (inputs.isEmpty()) {
            System.out.println("No test files found in " + testsDir.resolve("input"));
            System.exit(1);
        }

        int passed = 0;
        for (Path input : inputs) {
            String number = extractNumber(input.getFileName().toString());
            Path expected = testsDir.resolve("output").resolve("output_" + number + ".html");
            if (runTest(number, input, expected)) {
                passed++;
            }
        }

        System.out.println("----------------------------------");
        System.out.println("Passed " + passed + " of " + inputs.size() + " tests");
        System.exit(passed == inputs.size() ? 0 : 1);
    }

    /** Lists input_*.md files sorted by their number (1, 2, ..., 10, 11). */
    static List<Path> findInputFiles(Path dir) throws IOException {
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return files;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "input_*.md")) {
            for (Path p : stream) {
                files.add(p);
            }
        }
        Collections.sort(files, Comparator.comparingInt(p -> Integer.parseInt(extractNumber(p.getFileName().toString()))));
        return files;
    }

    /** "input_12.md" -> "12". */
    static String extractNumber(String fileName) {
        return fileName.substring("input_".length(), fileName.length() - ".md".length());
    }

    /** Runs one test and prints PASS or FAIL (with the first differing line). */
    static boolean runTest(String number, Path input, Path expectedFile) throws IOException {
        if (!Files.exists(expectedFile)) {
            System.out.println("FAIL  test " + number + " - missing " + expectedFile);
            return false;
        }
        String actual = normalize(MarkdownConverter.convert(FileHelper.readFile(input)));
        String expected = normalize(FileHelper.readFile(expectedFile));
        if (actual.equals(expected)) {
            System.out.println("PASS  test " + number + "  (" + input.getFileName() + ")");
            return true;
        }
        System.out.println("FAIL  test " + number + "  (" + input.getFileName() + ")");
        printFirstDifference(expected, actual);
        return false;
    }

    /** Ignores line-ending style and trailing whitespace at the end of the file. */
    static String normalize(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
    }

    static void printFirstDifference(String expected, String actual) {
        String[] e = expected.split("\n", -1);
        String[] a = actual.split("\n", -1);
        for (int i = 0; i < Math.max(e.length, a.length); i++) {
            String el = i < e.length ? e[i] : "<no line>";
            String al = i < a.length ? a[i] : "<no line>";
            if (!el.equals(al)) {
                System.out.println("      line " + (i + 1));
                System.out.println("      expected: " + el);
                System.out.println("      actual:   " + al);
                return;
            }
        }
    }
}
