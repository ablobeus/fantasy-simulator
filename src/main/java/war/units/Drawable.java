package war.units;

/**
 * Anything that has a picture in the GUI and a letter in the console.
 *
 * @author Engineer 2
 */
public interface Drawable {

    /** @return PNG file name without folder and extension, e.g. "mage" */
    String getSpriteName();

    /** @return character used when the grid is printed in the console */
    char getSymbol();
}
