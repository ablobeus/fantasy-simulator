package war.report;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds plain-text tables with aligned columns for the console and the output files.
 *
 * @author Engineer 4
 */
public class TextTable {

    /** Column titles. */
    private final String[] headers;
    /** Width of each column in characters. */
    private final int[] widths;
    /** Rows added so far (for tables printed all at once). */
    private final List<String[]> rows = new ArrayList<>();

    /**
     * @param headers column titles
     * @param widths  column widths (a title longer than its width widens the column)
     */
    public TextTable(String[] headers, int[] widths) {
        this.headers = headers; // the titles
        this.widths = new int[widths.length]; // own copy of the widths
        for (int i = 0; i < widths.length; i++) { // every column
            int titleLength = headers[i].length(); // characters in the title
            if (titleLength > widths[i]) { // the title does not fit
                this.widths[i] = titleLength; // widen the column
            } else { // the title fits
                this.widths[i] = widths[i]; // keep the given width
            }
        }
    }

    /** @param values one row of cell texts */
    public void addRow(String[] values) {
        rows.add(values); // keep the row
    }

    /** @return the line between the header and the rows */
    public String separator() {
        String text = "+"; // left border
        for (int i = 0; i < widths.length; i++) { // every column
            text = text + repeat('-', widths[i] + 2) + "+"; // dashes plus border
        }
        return text; // finished line
    }

    /** @return the header line */
    public String headerLine() {
        return formatRow(headers); // titles use the row format
    }

    /**
     * @param values cell texts
     * @return one formatted row
     */
    public String formatRow(String[] values) {
        String text = "|"; // left border
        for (int i = 0; i < widths.length; i++) { // every column
            String cell = ""; // missing cells are blank
            if (i < values.length) { // this cell was given
                cell = values[i]; // use it
            }
            text = text + " " + pad(cell, widths[i]) + " |"; // padded cell
        }
        return text; // finished row
    }

    /** @return the whole table (header, separators and every added row) */
    public String render() {
        String newLine = System.lineSeparator(); // line break of this computer
        String text = separator() + newLine; // top border
        text = text + headerLine() + newLine; // titles
        text = text + separator() + newLine; // under the titles
        for (String[] row : rows) { // every row
            text = text + formatRow(row) + newLine; // the row
        }
        text = text + separator(); // bottom border
        return text; // finished table
    }

    /**
     * @param text  cell text
     * @param width column width
     * @return text padded with spaces (numbers right-aligned, words left-aligned)
     */
    private static String pad(String text, int width) {
        if (text.length() >= width) { // already full
            return text; // no padding
        }
        String spaces = repeat(' ', width - text.length()); // the padding
        if (isNumber(text)) { // numbers line up on the right
            return spaces + text; // right-aligned
        }
        return text + spaces; // words line up on the left
    }

    /**
     * @param text cell text
     * @return true if the text looks like a number, e.g. "12", "-3.5" or "40.0%"
     */
    private static boolean isNumber(String text) {
        int start = 0; // index of the first digit
        if (text.startsWith("-") || text.startsWith("+")) { // a sign in front
            start = 1; // skip the sign
        }
        if (start >= text.length()) { // nothing after the sign
            return false; // not a number
        }
        for (int i = start; i < text.length(); i++) { // every remaining character
            char ch = text.charAt(i); // the character
            boolean digit = ch >= '0' && ch <= '9'; // 0..9
            boolean symbol = ch == '.' || ch == ',' || ch == '%'; // decimal point, thousands or percent
            if (!digit && !symbol) { // any other character
                return false; // not a number
            }
        }
        return true; // only number characters
    }

    /**
     * @param ch    the character
     * @param count how many times
     * @return a text made of the character repeated, e.g. repeat('-', 3) = "---"
     */
    private static String repeat(char ch, int count) {
        String text = ""; // text being built
        for (int i = 0; i < count; i++) { // count times
            text = text + ch; // add one character
        }
        return text; // finished text
    }
}
