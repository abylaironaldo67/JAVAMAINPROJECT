# Markdown-to-HTML Converter

A Java program that reads a plain-text Markdown (`.md`) file and converts it into a clean, valid HTML (`.html`) page.
It supports block-level elements (headings, lists, code blocks, horizontal rules, blockquotes, paragraphs) and
inline formatting (bold, italic, inline code, links). Built with pure string processing - no external libraries.

## Links

- **Presentation:** _paste link here_
- **Video demo:** _paste link here_

## Features

| Markdown | HTML |
|---|---|
| `# Title` ... `###### Title` | `<h1>` ... `<h6>` |
| `- item` or `* item` lines | `<ul><li>...</li></ul>` |
| `1. item` lines | `<ol><li>...</li></ol>` |
| ```` ``` ```` fenced block | `<pre><code>...</code></pre>` (no Markdown parsed inside) |
| `---` (also `***`, `___`) | `<hr>` |
| `> quote` | `<blockquote><p>...</p></blockquote>` |
| plain consecutive lines | `<p>...</p>` (paragraphs split by blank lines) |
| `**bold**` / `*italic*` / `***both***` | `<strong>` / `<em>` / `<strong><em>` |
| `` `code` `` | `<code>code</code>` |
| `[text](https://url)` | `<a href="https://url">text</a>` |
| raw `<`, `>`, `&` | `&lt;`, `&gt;`, `&amp;` (also inside code) |
| unmatched `**`, `*`, `[broken](link` | stay as literal text, no crash, no broken tags |

## Project structure

```
markdown-to-html/
├── src/
│   ├── Main.java               # command-line entry point
│   ├── MarkdownConverter.java  # block-level parsing (line-by-line state tracking)
│   ├── InlineParser.java       # inline parsing + HTML escaping
│   ├── FileHelper.java         # reading / writing UTF-8 files
│   └── TestRunner.java         # runs all test cases and prints PASS / FAIL
├── tests/
│   ├── input/   input_1.md ... input_16.md
│   └── output/  output_1.html ... output_16.html   (expected results)
├── docs/                       # presentation outline and video script
└── README.md
```

## How to build and run

Requires **Java 11 or newer** (developed with Java 21).

```bash
# compile
javac -encoding UTF-8 -d out src/*.java

# convert a file  (output defaults to the same name with .html)
java -cp out Main tests/input/input_1.md result.html

# run all tests
java -cp out TestRunner
```

**IntelliJ IDEA:** mark `src` as *Sources Root*, then run `Main` (it will ask for a file path if no arguments are given)
or run `TestRunner`.

## Overview

### Design

The converter works in two levels, each in its own class:

1. **Block level** (`MarkdownConverter`) - the file is split into lines and read from top to bottom. For each line the
   program decides which block starts there (code fence, heading, rule, blockquote, list or paragraph). Each block parser
   consumes as many lines as it needs and returns the index of the next unread line - this is the "state tracking"
   (for example, inside a code fence every line is kept as-is until the closing fence).
2. **Inline level** (`InlineParser`) - the text inside a block is converted to HTML (bold, italic, code, links, escaping).

The output follows this page template:

```html
<!DOCTYPE html>
<html>
<head><meta charset="UTF-8"><title>Converted Document</title></head>
<body>
...blocks, one per line...
</body>
</html>
```

### Algorithms and data structures

- **Line-by-line state machine** over a `List<String>` of lines; every block parser returns the next line index.
- **Regular expressions** (`java.util.regex`) to classify lines (heading, rule, list item) and to find inline markers.
  Inline patterns *require a closing marker*, so unmatched markers are never converted.
- **Protect - escape - format - restore** for inline text:
  1. code spans and link URLs are replaced by placeholder tokens (stored in a `List<String>`), so no other rule can change them;
  2. the rest of the text is HTML-escaped (`&`, `<`, `>`);
  3. links, bold and italic are converted (longest marker first: `***`, `**`, `*`);
  4. placeholders are replaced with the final HTML.
- **StringBuilder / String.join** to build the output efficiently.

### Challenges and how they were solved

- *Markdown inside code must not be parsed* - code spans are protected by placeholders; fenced blocks are only escaped.
- *Escaping must not break the tags we generate* - text is escaped **before** the HTML tags are added.
- *`*` is used for lists, rules and emphasis* - rule check comes first, a list needs a space after the marker,
  italic must not start or end with a space (so `2 * 3 * 4` stays plain).
- *Unmatched markers* - every regex needs both opening and closing marker.
- *Windows line endings (CRLF)* - normalised to `\n` before splitting (test 15).
- *Unclosed code fence* - the block runs to the end of the file instead of crashing (test 16).

### Possible improvements

- Nested lists and task lists, tables, images `![alt](src)`, underscore emphasis `_text_`.
- Language class for fenced code (` ```java ` -> `class="language-java"`).
- Setext headings (`Title` + `====`), hard line breaks, reference-style links.
- Command-line option to wrap output in a stylesheet.

## Tests

16 test cases, each as a separate input and expected-output file (`tests/input/input_N.md`, `tests/output/output_N.html`).

| # | What is tested |
|---|---|
| 1 | Sample from the assignment (all features together) |
| 2 | Headings h1-h6, 7 hashes and `#NoSpace` (not headings) |
| 3 | Bold, italic, bold+italic, `2 * 3 * 4` stays plain |
| 4 | Inline code, escaping and no formatting inside code |
| 5 | Links: several per line, `&` in URL, formatted link text |
| 6 | Unordered lists with `-` and `*`, separated lists |
| 7 | Ordered lists, switching between ordered and unordered |
| 8 | Fenced code blocks (no parsing inside, blank lines kept, language tag) |
| 9 | Horizontal rules `---`, `***`, `-----`, `___` |
| 10 | Blockquotes, multi-line paragraphs, indentation, many blank lines |
| 11 | **Edge:** unmatched `**`, `*`, `[broken](link`, brackets only |
| 12 | **Edge:** raw HTML and `&` escaping everywhere |
| 13 | **Edge:** empty / whitespace-only file |
| 14 | **Edge:** Unicode (Russian) text |
| 15 | **Edge:** Windows `CRLF` line endings |
| 16 | **Edge:** unclosed code fence |

Expected result of `java -cp out TestRunner`:

```
PASS  test 1  (input_1.md)
...
PASS  test 16  (input_16.md)
----------------------------------
Passed 16 of 16 tests
```

## Screenshots

_Add screenshots here:_

1. `![Tests passing](docs/screenshot_tests.png)` - TestRunner output
2. `![Input](docs/screenshot_input.png)` - input_1.md
3. `![Result in browser](docs/screenshot_browser.png)` - output opened in a browser
