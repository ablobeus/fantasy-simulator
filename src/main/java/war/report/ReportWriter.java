package war.report;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Sends report lines to the console (optional) and keeps them for saving to a text file.
 *
 * @author Engineer 4
 */
public class ReportWriter {

    /** Every line written so far. */
    private final List<String> lines = new ArrayList<>();
    /** True if lines are also printed to the console. */
    private final boolean echo;

    /** @param echo true to print every line to the console as well */
    public ReportWriter(boolean echo) {
        this.echo = echo; // remember the choice
    }

    /** @param text one or more lines to write */
    public void line(String text) {
        lines.add(text); // keep for the file
        if (echo) { // console wanted
            System.out.println(text); // show it now
        }
    }

    /** Writes an empty line. */
    public void blank() {
        line(""); // empty line
    }

    /**
     * Saves everything written so far.
     *
     * @param file file to create or replace
     * @return true if the file was saved
     */
    public boolean save(File file) {
        File folder = file.getParentFile(); // folder of the file
        if (folder != null) { // a folder was given
            folder.mkdirs(); // make sure it exists
        }
        try { // file writing can fail
            PrintWriter writer = new PrintWriter(file, "UTF-8"); // open the file
            for (String text : lines) { // every line
                writer.println(text); // write it
            }
            writer.close(); // finish the file
            return true; // success
        } catch (IOException e) { // disk full, no permission, ...
            System.out.println("Could not save " + file + ": " + e.getMessage()); // tell the user
            return false; // failure handled, program continues
        }
    }
}
