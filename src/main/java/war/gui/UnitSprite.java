package war.gui;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Group;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import war.army.Side;
import war.units.Unit;
import war.units.UnitState;

/**
 * The animated picture of one unit: it walks with alternating legs while it moves, shows an
 * attack pose when it strikes or casts, a hurt pose with a knock-back when hit, and lies down
 * when it dies. A shared clock in {@link GridView} calls {@link #tick(long)} several times a second.
 * It also listens for the end of its own walk animation (see {@link #handle}).
 *
 * @author Engineer 4
 */
public final class UnitSprite extends Group implements EventHandler<ActionEvent> {

    /** The poses a unit can show. */
    public enum Pose {
        /** Standing. */
        IDLE(""),
        /** Right leg forward. */
        WALK1("walk1"),
        /** Left leg forward. */
        WALK2("walk2"),
        /** Striking, shooting or casting. */
        ATTACK("attack"),
        /** Just got hit. */
        HURT("hurt"),
        /** Lying dead. */
        DEAD("dead");

        /** File name suffix of the pose. */
        private final String fileSuffix;

        /** @param fileSuffix file name suffix of the pose */
        Pose(String fileSuffix) {
            this.fileSuffix = fileSuffix; // e.g. "walk1"
        }
    }

    /** Time each walking frame is shown, in nanoseconds (8 steps per second). */
    private static final long WALK_FRAME_NANOS = 125000000L;
    /** Size of one cell in pixels. */
    private final int cell;
    /** Picture of every pose; the index is the pose number (pose.ordinal()). */
    private final Image[] poses;
    /** The unit's picture. */
    private final ImageView picture = new ImageView();
    /** Dark bar behind the HP bar. */
    private final Rectangle barBack;
    /** Coloured HP bar. */
    private final Rectangle bar;
    /** Glide between cells (reused for every move). */
    private final TranslateTransition glide;
    /** Knock-back shake when hit (reused). */
    private final TranslateTransition knock;
    /** Row where the sprite stands now. */
    private int row = -1;
    /** Column where the sprite stands now. */
    private int col = -1;
    /** True while gliding to a new cell (shows the walk cycle). */
    private boolean walking;
    /** Pose forced for a short time (attack or hurt), or null. */
    private Pose lockedPose;
    /** Clock time (nanoseconds) when the forced pose ends. */
    private long lockUntil;
    /** True once the death or abduction animation started (no more pose changes). */
    private boolean finished;

    /**
     * Builds the sprite of a unit.
     *
     * @param unit    the unit
     * @param sprites sprite cache (all poses are loaded once)
     * @param cell    cell size in pixels
     */
    public UnitSprite(Unit unit, SpriteManager sprites, int cell) {
        this.cell = cell; // remember the size
        Pose[] allPoses = Pose.values(); // every pose
        poses = new Image[allPoses.length]; // one picture per pose
        for (int i = 0; i < allPoses.length; i++) { // every pose
            poses[i] = sprites.unitPose(unit, allPoses[i].fileSuffix); // its picture (falls back to the normal sprite)
        }
        picture.setImage(imageOf(Pose.IDLE)); // start standing
        picture.setFitWidth(cell); // fit the cell
        picture.setFitHeight(cell); // fit the cell
        picture.setSmooth(true); // smooth scaling looks better when shrinking
        if (unit.getSide() == Side.HORDE) { // the Horde starts on the right
            picture.setScaleX(-1); // face left at the start
        }
        barBack = new Rectangle(2, cell - 3, cell - 4, 3); // x, y, width, height
        barBack.setFill(Color.rgb(0, 0, 0, 0.6)); // dark background
        bar = new Rectangle(2, cell - 3, cell - 4, 3); // same place as the background
        getChildren().addAll(picture, barBack, bar); // layers
        glide = new TranslateTransition(Duration.ZERO, this); // reused for every move
        glide.setToX(0); // a glide always ends at the target cell
        glide.setToY(0); // a glide always ends at the target cell
        glide.setOnFinished(this); // stop the walk cycle on arrival (see handle)
        knock = new TranslateTransition(Duration.millis(45), picture); // small shake of the picture only
        knock.setByX(-3); // pushed back
        knock.setAutoReverse(true); // and forward again
        knock.setCycleCount(4); // two quick shakes
    }

    /**
     * Called by JavaFX when the walk animation reaches the target cell.
     *
     * @param e the "animation finished" event
     */
    @Override
    public void handle(ActionEvent e) {
        walking = false; // standing again
    }

    /**
     * @param pose a pose
     * @return the picture of that pose
     */
    private Image imageOf(Pose pose) {
        return poses[pose.ordinal()]; // the pose number is the array index
    }

    /**
     * Puts the sprite on a cell immediately (no animation).
     *
     * @param newRow row
     * @param newCol column
     */
    public void placeAt(int newRow, int newCol) {
        glide.stop(); // cancel an unfinished glide
        walking = false; // standing
        row = newRow; // remember the row
        col = newCol; // remember the column
        setLayoutX(newCol * (double) cell); // pixel x
        setLayoutY(newRow * (double) cell); // pixel y
        setTranslateX(0); // no offset
        setTranslateY(0); // no offset
    }

    /**
     * Walks the sprite from where it is drawn now to a new cell.
     *
     * @param newRow   row
     * @param newCol   column
     * @param duration length of the walk (zero = jump)
     */
    public void glideTo(int newRow, int newCol, Duration duration) {
        if (finished) { // dead
            return; // nothing to animate
        }
        if (newRow == row && newCol == col) { // did not move
            return; // nothing to animate
        }
        face(newCol - col); // look where it is going
        double startX = getLayoutX() + getTranslateX(); // where it is drawn now (even mid-glide)
        double startY = getLayoutY() + getTranslateY(); // where it is drawn now (even mid-glide)
        placeAt(newRow, newCol); // stop the old glide and jump the layout to the target cell
        if (duration.toMillis() <= 0) { // no animation wanted
            return; // already at the target
        }
        setTranslateX(startX - getLayoutX()); // but draw it at the old place
        setTranslateY(startY - getLayoutY()); // but draw it at the old place
        glide.setDuration(duration); // length of this walk
        walking = true; // show the walk cycle
        glide.playFromStart(); // slide the offset back to zero
    }

    /** @param dx positive = turn right, negative = turn left, zero = keep facing */
    public void face(int dx) {
        if (dx > 0) { // going or aiming right
            picture.setScaleX(1); // face right
        } else if (dx < 0) { // going or aiming left
            picture.setScaleX(-1); // face left
        }
    }

    /**
     * Shows a pose for a short time (attack or hurt), then the normal walk/idle cycle continues.
     *
     * @param pose     the pose
     * @param duration how long it is shown
     */
    public void hold(Pose pose, Duration duration) {
        if (finished) { // dead
            return; // keep the dead pose
        }
        lockedPose = pose; // remember the pose
        long nanos = (long) (duration.toMillis() * 1000000L); // milliseconds to nanoseconds
        lockUntil = System.nanoTime() + nanos; // when it ends
        picture.setImage(imageOf(pose)); // show it now
    }

    /**
     * Hurt pose with a knock-back shake, unless the unit is busy attacking.
     *
     * @param duration how long the hurt pose is shown
     */
    public void hurt(Duration duration) {
        if (finished) { // dead
            return; // nothing to show
        }
        boolean attacking = lockedPose == Pose.ATTACK && System.nanoTime() < lockUntil; // in the middle of an attack
        if (!attacking) { // free to show pain
            hold(Pose.HURT, duration); // hurt pose
        }
        knock.stop(); // restart the shake
        picture.setTranslateX(0); // from the normal place
        knock.playFromStart(); // shake
    }

    /**
     * Called by the shared clock: picks the pose to show right now.
     *
     * @param now clock time in nanoseconds
     */
    public void tick(long now) {
        if (finished) { // dead or abducted
            return; // pose is final
        }
        Pose pose; // pose to show
        if (lockedPose != null && now < lockUntil) { // a forced pose is still active
            pose = lockedPose; // keep it
        } else if (walking) { // moving between cells
            lockedPose = null; // forced pose is over
            long frame = now / WALK_FRAME_NANOS; // walking frame number
            if (frame % 2 == 0) { // even frame
                pose = Pose.WALK1; // right leg forward
            } else { // odd frame
                pose = Pose.WALK2; // left leg forward
            }
        } else { // standing
            lockedPose = null; // forced pose is over
            pose = Pose.IDLE; // stand
        }
        picture.setImage(imageOf(pose)); // show it
        if (walking && pose == Pose.WALK1) { // a step
            picture.setTranslateY(-1); // small bounce while walking
        } else { // other poses
            picture.setTranslateY(0); // on the ground
        }
    }

    /**
     * Updates the HP bar and transparency.
     *
     * @param unit the unit
     */
    public void updateStatus(Unit unit) {
        double ratio = unit.getHpRatio(); // health fraction
        double width = (cell - 4) * ratio; // bar length = health
        if (width < 1) { // almost dead
            width = 1; // keep a sliver visible
        }
        bar.setWidth(width); // bar length
        if (ratio > 0.6) { // healthy
            bar.setFill(Color.LIMEGREEN); // green
        } else if (ratio > 0.3) { // hurt
            bar.setFill(Color.GOLD); // yellow
        } else { // badly hurt
            bar.setFill(Color.RED); // red
        }
        if (unit.getState() == UnitState.FIGHTING) { // fighting
            picture.setOpacity(1.0); // fully visible
        } else { // retreating or recharging
            picture.setOpacity(0.75); // slightly faded
        }
    }

    /**
     * Death: the unit falls (dead pose), stays a moment, then fades away and is removed.
     *
     * @param layer the layer holding this sprite (it is removed from there at the end)
     */
    public void die(Pane layer) {
        if (finished) { // already dying
            return; // nothing more
        }
        finished = true; // no more pose changes
        glide.stop(); // stop where it is
        picture.setImage(imageOf(Pose.DEAD)); // lying on the ground
        picture.setTranslateY(0); // on the ground
        barBack.setVisible(false); // no HP bar for the dead
        bar.setVisible(false); // no HP bar for the dead
        PauseTransition lie = new PauseTransition(Duration.millis(1400)); // lie there a moment
        FadeTransition fade = new FadeTransition(Duration.millis(900), this); // then fade
        fade.setToValue(0); // invisible
        SequentialTransition seq = new SequentialTransition(lie, fade); // one after the other
        seq.setOnFinished(new RemoveNode(layer, this)); // then remove
        seq.play(); // start
    }

    /**
     * Abduction: the unit glows green, spins and floats up into the UFO, then is removed.
     *
     * @param liftPixels how far up the UFO is
     * @param layer      the layer holding this sprite (it is removed from there at the end)
     */
    public void abduct(double liftPixels, Pane layer) {
        if (finished) { // already gone
            return; // nothing more
        }
        finished = true; // no more pose changes
        glide.stop(); // stop where it is
        picture.setImage(imageOf(Pose.HURT)); // struggling
        barBack.setVisible(false); // no HP bar
        bar.setVisible(false); // no HP bar
        setEffect(new DropShadow(14, Color.rgb(90, 255, 140))); // green glow
        TranslateTransition up = new TranslateTransition(Duration.millis(1100), this); // float up
        up.setByY(-liftPixels); // into the UFO
        ScaleTransition shrink = new ScaleTransition(Duration.millis(1100), this); // get smaller
        shrink.setToX(0.25); // tiny
        shrink.setToY(0.25); // tiny
        RotateTransition spin = new RotateTransition(Duration.millis(1100), this); // spin
        spin.setByAngle(540); // one and a half turns
        FadeTransition fade = new FadeTransition(Duration.millis(1100), this); // disappear
        fade.setToValue(0); // invisible at the end
        ParallelTransition all = new ParallelTransition(up, shrink, spin, fade); // together
        all.setOnFinished(new RemoveNode(layer, this)); // then remove
        all.play(); // start
    }

    /** @return true once the unit is dying or abducted */
    public boolean isFinished() {
        return finished; // value
    }

    /** @return pixel x of the cell centre */
    public double centerX() {
        return col * (double) cell + cell / 2.0; // centre of the column
    }

    /** @return pixel y of the cell centre */
    public double centerY() {
        return row * (double) cell + cell / 2.0; // centre of the row
    }
}
