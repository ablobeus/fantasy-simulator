package war.gui;

import javafx.scene.image.ImageView;

/**
 * An open earthquake hole drawn on the board. It stays until the cracked ground has settled.
 *
 * @author Engineer 4
 */
public class Crater {

    /** The crater picture. */
    private final ImageView view;
    /** Centre row. */
    private final int row;
    /** Centre column. */
    private final int col;
    /** Radius in cells. */
    private final int radius;

    /**
     * @param view   the picture
     * @param row    centre row
     * @param col    centre column
     * @param radius radius in cells
     */
    public Crater(ImageView view, int row, int col, int radius) {
        this.view = view; // store the picture
        this.row = row; // store the row
        this.col = col; // store the column
        this.radius = radius; // store the radius
    }

    /** @return the crater picture */
    public ImageView getView() {
        return view; // value
    }

    /** @return centre row */
    public int getRow() {
        return row; // value
    }

    /** @return centre column */
    public int getCol() {
        return col; // value
    }

    /** @return radius in cells */
    public int getRadius() {
        return radius; // value
    }
}
