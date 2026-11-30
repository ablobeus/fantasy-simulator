package war.gui;

import javafx.scene.control.ListCell;

/**
 * One row of the battle feed. It shows the event text in the colour that matches the event
 * (see {@link EventFeed#colorFor(String)}).
 *
 * @author Engineer 4
 */
public class FeedCell extends ListCell<String> {

    /** Creates an empty row. */
    public FeedCell() {
        super(); // nothing extra to set up
    }

    /**
     * Called by JavaFX whenever this row must show a different line.
     *
     * @param item  the event text, or null
     * @param empty true if this row has no line
     */
    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty); // default behaviour
        if (empty || item == null) { // nothing to show in this row
            setText(null); // no text
            setStyle(""); // default colour
        } else { // a line to show
            setText(item); // the line
            String color = EventFeed.colorFor(item); // colour for this kind of event
            setStyle("-fx-text-fill: " + color + ";"); // its colour
        }
    }
}
