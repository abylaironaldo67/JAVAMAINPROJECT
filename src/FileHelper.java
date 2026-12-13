import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Small helper for reading and writing text files (always UTF-8).
 */
public class FileHelper {

    /** Reads a whole text file into a single string. */
    public static String readFile(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    /** Writes text to a file, creating parent folders if needed. */
    public static void writeFile(Path path, String content) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(path, content.getBytes(StandardCharsets.UTF_8));
    }

    /** Returns "notes.html" for "notes.md" (or "notes" + ".html" if there is no extension). */
    public static String changeExtensionToHtml(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String base = (dot > 0) ? fileName.substring(0, dot) : fileName;
        return base + ".html";
    }
}
