package war.gui;

import javafx.collections.ObservableList;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.util.Callback;

/**
 * The battle feed: every event line, coloured by type (floods blue, quakes orange,
 * reinforcements by army colour, commander decisions green, results gold).
 * It is also the "cell factory" of its own list: JavaFX calls {@link #call} to make each row.
 *
 * @author Engineer 4
 */
public final class EventFeed extends ListView<String> implements Callback<ListView<String>, ListCell<String>> {

    /** Most lines kept (older ones are dropped so the list stays fast). */
    private static final int MAX_LINES = 300;

    /** Builds an empty feed. */
    public EventFeed() {
        setFocusTraversable(false); // keyboard focus stays on the game
        setCellFactory(this); // JavaFX asks this object for every row (see call)
    }

    /**
     * Makes one row of the feed.
     *
     * @param list the list asking for a row
     * @return a new coloured row
     */
    @Override
    public ListCell<String> call(ListView<String> list) {
        return new FeedCell(); // a row that colours its text
    }

    /**
     * Adds a line and scrolls to it.
     *
     * @param line event text
     */
    public void add(String line) {
        ObservableList<String> items = getItems(); // the lines in the list
        items.add(line); // append
        if (items.size() > MAX_LINES) { // too many
            items.remove(0); // drop the oldest
        }
        scrollTo(items.size() - 1); // newest visible
    }

    /** Removes every line. */
    public void clear() {
        ObservableList<String> items = getItems(); // the lines in the list
        items.clear(); // empty list
    }

    /**
     * @param line an event line
     * @return CSS colour for that kind of event
     */
    static String colorFor(String line) {
        if (line.contains("UFO") || line.contains("ALIEN")) { // aliens
            return "#7dff9a"; // alien green
        }
        if (line.contains("FLOOD") || line.contains("receded")) { // water
            return "#6fb6ff"; // blue
        }
        if (line.contains("EARTHQUAKE") || line.contains("settled")) { // quake
            return "#ffad5c"; // orange
        }
        if (line.contains("MANA STORM") || line.contains("storm")) { // magic
            return "#c6a8ff"; // purple
        }
        if (line.contains("Kingdom reinforcement")) { // our wave
            return "#7fb0ff"; // Kingdom blue
        }
        if (line.contains("Horde reinforcement")) { // enemy wave
            return "#ff8a80"; // Horde red
        }
        if (line.contains("Commander")) { // a decision
            return "#5fe3a1"; // green
        }
        if (line.startsWith("RESULT") || line.startsWith("New battle")) { // headline
            return "#ffc65c"; // gold
        }
        return "#c9d1e6"; // default
    }
}
