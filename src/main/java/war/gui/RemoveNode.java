package war.gui;

import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.layout.Pane;

/**
 * Removes one picture from the screen when an animation finishes.
 * Usage: {@code animation.setOnFinished(new RemoveNode(layer, picture));}
 *
 * @author Engineer 4
 */
public class RemoveNode implements EventHandler<ActionEvent> {

    /** The layer that holds the picture. */
    private final Pane parent;
    /** The picture to remove. */
    private final Node node;

    /**
     * @param parent the layer that holds the picture
     * @param node   the picture to remove
     */
    public RemoveNode(Pane parent, Node node) {
        this.parent = parent; // remember the layer
        this.node = node; // remember the picture
    }

    /** @param event the "animation finished" event */
    @Override
    public void handle(ActionEvent event) {
        parent.getChildren().remove(node); // take the picture off the screen
    }
}
