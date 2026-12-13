import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

/**
 * Command-line entry point.
 *
 * Usage:   java Main <input.md> [output.html]
 * Without arguments the program asks for the input file path.
 */
public class Main {

    public static void main(String[] args) {
        String inputName;
        String outputName;

        if (args.length >= 1) {
            inputName = args[0];
            outputName = (args.length >= 2) ? args[1] : defaultOutputName(inputName);
        } else {
            Scanner scanner = new Scanner(System.in);
            System.out.print("Path to Markdown file (e.g. tests/input/input_1.md): ");
            inputName = scanner.nextLine().trim();
            outputName = defaultOutputName(inputName);
        }

        try {
            convertFile(Paths.get(inputName), Paths.get(outputName));
            System.out.println("Done! Created: " + outputName);
        } catch (IOException e) {
            System.err.println("Error: cannot read/write file - " + e.getMessage());
            System.exit(1);
        }
    }

    /** Reads a .md file, converts it and writes the .html file. */
    static void convertFile(Path input, Path output) throws IOException {
        String markdown = FileHelper.readFile(input);
        String html = MarkdownConverter.convert(markdown);
        FileHelper.writeFile(output, html);
    }

    /** input.md -> input.html (next to the input file). */
    static String defaultOutputName(String inputName) {
        return FileHelper.changeExtensionToHtml(inputName);
    }
}
