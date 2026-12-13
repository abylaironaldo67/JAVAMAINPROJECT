import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Block-level parsing: reads the Markdown line by line and decides which block
 * (heading, list, code block, rule, blockquote, paragraph) each line belongs to.
 *
 * Data structures: the document is a List<String> of lines; the output is built
 * in a List<String> of HTML lines which is joined at the end.
 */
public class MarkdownConverter {

    private static final Pattern HEADING = Pattern.compile("^\\s*(#{1,6})\\s+(\\S.*?)\\s*$");
    private static final Pattern HORIZONTAL_RULE = Pattern.compile("^\\s*([-*_])(\\s*\\1){2,}\\s*$");
    private static final Pattern UNORDERED_ITEM = Pattern.compile("^\\s*[-*]\\s+(\\S.*?)\\s*$");
    private static final Pattern ORDERED_ITEM = Pattern.compile("^\\s*\\d+\\.\\s+(\\S.*?)\\s*$");

    // ------------------------------------------------------------------
    // Public entry points
    // ------------------------------------------------------------------

    /** Converts Markdown text to a complete HTML document. */
    public static String convert(String markdown) {
        return buildDocument(convertBody(markdown));
    }

    /** Converts Markdown text to the HTML lines that go inside <body>. */
    public static List<String> convertBody(String markdown) {
        List<String> lines = splitLines(markdown);
        List<String> html = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (isBlank(line)) {
                i++;
            } else if (isFence(line)) {
                i = parseCodeBlock(lines, i, html);
            } else if (isHeading(line)) {
                html.add(renderHeading(line));
                i++;
            } else if (isHorizontalRule(line)) {
                html.add("<hr>");
                i++;
            } else if (isBlockquote(line)) {
                i = parseBlockquote(lines, i, html);
            } else if (isUnorderedItem(line) || isOrderedItem(line)) {
                i = parseList(lines, i, html);
            } else {
                i = parseParagraph(lines, i, html);
            }
        }
        return html;
    }

    /** Wraps body lines into the final HTML page (format of the assignment sample). */
    public static String buildDocument(List<String> bodyLines) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html>\n");
        sb.append("<head><meta charset=\"UTF-8\"><title>Converted Document</title></head>\n");
        sb.append("<body>\n");
        for (String line : bodyLines) {
            sb.append(line).append('\n');
        }
        sb.append("</body>\n");
        sb.append("</html>\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Line classification helpers
    // ------------------------------------------------------------------

    /** Normalises Windows/Mac line endings and splits the text into lines. */
    static List<String> splitLines(String text) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        List<String> lines = new ArrayList<>();
        for (String line : normalized.split("\n", -1)) {
            lines.add(line);
        }
        return lines;
    }

    static boolean isBlank(String line) {
        return line.trim().isEmpty();
    }

    static boolean isFence(String line) {
        return line.trim().startsWith("```");
    }

    static boolean isHeading(String line) {
        return HEADING.matcher(line).matches();
    }

    static boolean isHorizontalRule(String line) {
        return HORIZONTAL_RULE.matcher(line).matches();
    }

    static boolean isBlockquote(String line) {
        return line.trim().startsWith(">");
    }

    static boolean isUnorderedItem(String line) {
        return !isHorizontalRule(line) && UNORDERED_ITEM.matcher(line).matches();
    }

    static boolean isOrderedItem(String line) {
        return ORDERED_ITEM.matcher(line).matches();
    }

    /** True if the line starts any block other than a plain paragraph. */
    static boolean isBlockStart(String line) {
        return isFence(line) || isHeading(line) || isHorizontalRule(line)
                || isBlockquote(line) || isUnorderedItem(line) || isOrderedItem(line);
    }

    // ------------------------------------------------------------------
    // Block parsers (each returns the index of the next unread line)
    // ------------------------------------------------------------------

    /** # to ###### -> <h1> to <h6>. */
    static String renderHeading(String line) {
        Matcher m = HEADING.matcher(line);
        m.matches();
        int level = m.group(1).length();
        return "<h" + level + ">" + InlineParser.parse(m.group(2)) + "</h" + level + ">";
    }

    /** Fenced code block: no Markdown inside, only HTML escaping. */
    static int parseCodeBlock(List<String> lines, int start, List<String> html) {
        List<String> codeLines = new ArrayList<>();
        int i = start + 1;
        while (i < lines.size() && !isFence(lines.get(i))) {
            codeLines.add(InlineParser.escapeHtml(lines.get(i)));
            i++;
        }
        boolean closed = i < lines.size();
        if (!closed) {
            // Unclosed fence: the block runs to the end of the file; drop trailing blank lines.
            while (!codeLines.isEmpty() && codeLines.get(codeLines.size() - 1).isEmpty()) {
                codeLines.remove(codeLines.size() - 1);
            }
        }
        html.add("<pre><code>" + String.join("\n", codeLines) + "</code></pre>");
        return closed ? i + 1 : i; // skip the closing fence if there is one
    }

    /** Consecutive "> " lines -> one <blockquote>; a bare ">" starts a new paragraph. */
    static int parseBlockquote(List<String> lines, int start, List<String> html) {
        List<String> paragraphs = new ArrayList<>();
        List<String> current = new ArrayList<>();
        int i = start;
        while (i < lines.size() && isBlockquote(lines.get(i))) {
            String content = stripQuoteMarker(lines.get(i));
            if (content.isEmpty()) {
                flushParagraph(current, paragraphs);
            } else {
                current.add(content);
            }
            i++;
        }
        flushParagraph(current, paragraphs);

        StringBuilder sb = new StringBuilder("<blockquote>");
        for (String p : paragraphs) {
            sb.append("<p>").append(p).append("</p>");
        }
        sb.append("</blockquote>");
        html.add(sb.toString());
        return i;
    }

    /** Removes the leading ">" (and one optional space) from a quoted line. */
    static String stripQuoteMarker(String line) {
        String s = line.trim().substring(1);
        return s.trim();
    }

    /** Joins collected lines into one converted paragraph string. */
    private static void flushParagraph(List<String> current, List<String> paragraphs) {
        if (!current.isEmpty()) {
            paragraphs.add(InlineParser.parse(String.join(" ", current)));
            current.clear();
        }
    }

    /** Groups consecutive items of the same kind into one <ul> or <ol>. */
    static int parseList(List<String> lines, int start, List<String> html) {
        boolean ordered = isOrderedItem(lines.get(start));
        String tag = ordered ? "ol" : "ul";
        html.add("<" + tag + ">");
        int i = start;
        while (i < lines.size() && (ordered ? isOrderedItem(lines.get(i)) : isUnorderedItem(lines.get(i)))) {
            html.add("  <li>" + InlineParser.parse(extractListText(lines.get(i), ordered)) + "</li>");
            i++;
        }
        html.add("</" + tag + ">");
        return i;
    }

    /** Returns the text of a list item without its "- ", "* " or "1. " marker. */
    static String extractListText(String line, boolean ordered) {
        Matcher m = (ordered ? ORDERED_ITEM : UNORDERED_ITEM).matcher(line);
        m.matches();
        return m.group(1);
    }

    /** Consecutive plain lines -> one <p>, ended by a blank line or another block. */
    static int parseParagraph(List<String> lines, int start, List<String> html) {
        List<String> parts = new ArrayList<>();
        int i = start;
        while (i < lines.size() && !isBlank(lines.get(i)) && (i == start || !isBlockStart(lines.get(i)))) {
            parts.add(lines.get(i).trim());
            i++;
        }
        html.add("<p>" + InlineParser.parse(String.join(" ", parts)) + "</p>");
        return i;
    }
}
