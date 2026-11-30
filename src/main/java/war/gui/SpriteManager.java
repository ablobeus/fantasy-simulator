package war.gui;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import war.army.Side;
import war.units.Unit;
import war.world.Terrain;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads every PNG once and keeps it in a cache. A missing or broken file is replaced by a
 * coloured square, so a missing sprite never crashes the program.
 * Adding a new unit type only needs a new PNG named after {@link Unit#getSpriteName()}.
 *
 * @author Engineer 4
 */
public class SpriteManager {

    /** Size of the fallback square in pixels. */
    private static final int FALLBACK_SIZE = 48;
    /** Loaded images by path, e.g. "kingdom/mage". */
    private final Map<String, Image> cache = new HashMap<>();

    /** Creates a new SpriteManager. */
    public SpriteManager() {
        super(); // nothing extra to set up
    }

    /**
     * @param path path under /sprites without ".png", e.g. "terrain/river"
     * @return the image (loaded once)
     */
    public Image get(String path) {
        Image image = cache.get(path); // already loaded?
        if (image == null) { // first request
            image = load(path); // read the file
            cache.put(path, image); // keep it
        }
        return image; // the picture
    }

    /**
     * @param unit a unit
     * @return its sprite (army folder + type name)
     */
    public Image unit(Unit unit) {
        String path = basePath(unit); // e.g. horde/archer
        return get(path); // the picture
    }

    /**
     * @param unit a unit
     * @return its sprite path without pose, e.g. "horde/archer"
     */
    private static String basePath(Unit unit) {
        Side side = unit.getSide(); // the unit's army
        return side.getSpriteFolder() + "/" + unit.getSpriteName(); // army folder + type name
    }

    /**
     * One pose of a unit, e.g. "walk1" gives kingdom/mage_walk1.png. If that pose file does not
     * exist (for example new art without all poses yet), the normal sprite is used instead.
     *
     * @param unit a unit
     * @param pose pose name ("walk1", "walk2", "attack", "hurt", "dead"), or "" for the normal sprite
     * @return the pose picture
     */
    public Image unitPose(Unit unit, String pose) {
        String base = basePath(unit); // e.g. horde/archer
        return pose(base, pose); // pose with fallback
    }

    /**
     * @param base sprite path without pose, e.g. "kingdom/warrior"
     * @param pose pose name, or "" for the normal sprite
     * @return the pose picture, or the normal sprite when the pose file is missing
     */
    public Image pose(String base, String pose) {
        if (pose.isEmpty()) { // normal sprite wanted
            return get(base); // base picture
        }
        String path = base + "_" + pose; // e.g. kingdom/warrior_walk1
        if (exists(path)) { // the pose picture is there
            return get(path); // use it
        }
        return get(base); // fall back to the normal sprite
    }

    /**
     * @param path sprite path without ".png"
     * @return true if the PNG file is in the resources
     */
    public boolean exists(String path) {
        URL file = SpriteManager.class.getResource("/sprites/" + path + ".png"); // look it up
        return file != null; // found or not
    }

    /**
     * @param terrain a terrain type
     * @return its tile
     */
    public Image terrain(Terrain terrain) {
        return get("terrain/" + terrain.getSpriteName()); // e.g. terrain/flooded
    }

    /**
     * @param path sprite path
     * @return the image from the resources, or a fallback square
     */
    private Image load(String path) {
        InputStream in = SpriteManager.class.getResourceAsStream("/sprites/" + path + ".png"); // open the PNG
        if (in == null) { // file not found
            return fallback(path); // coloured square
        }
        Image image = new Image(in); // decode the PNG
        try { // closing the file can fail
            in.close(); // done reading
        } catch (IOException e) { // closing failed
            System.out.println("Could not close " + path + ": " + e.getMessage()); // report it, keep going
        }
        if (image.isError()) { // broken file
            return fallback(path); // coloured square
        }
        return image; // the picture
    }

    /**
     * @param path sprite path (decides the colour)
     * @return a plain coloured square
     */
    private Image fallback(String path) {
        WritableImage image = new WritableImage(FALLBACK_SIZE, FALLBACK_SIZE); // empty picture
        PixelWriter writer = image.getPixelWriter(); // pixel access
        int hue = Math.abs(path.hashCode()) % 360; // a colour angle picked from the name
        Color color = Color.hsb(hue, 0.6, 0.85); // colour from the name
        for (int x = 0; x < FALLBACK_SIZE; x++) { // every column
            for (int y = 0; y < FALLBACK_SIZE; y++) { // every row
                writer.setColor(x, y, color); // paint the pixel
            }
        }
        return image; // the square
    }
}
