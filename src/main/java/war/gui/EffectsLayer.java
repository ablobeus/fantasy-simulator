package war.gui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import war.army.Side;

import java.util.Random;

/**
 * Everything that flies, explodes or glows over the battlefield: arrows, fireballs, meteors,
 * sword slashes, damage numbers, souls, flood surges and splashes, earthquake dust, the mana
 * storm and the alien UFO. Each effect is a short-lived node that removes itself when done.
 *
 * @author Engineer 4
 */
public final class EffectsLayer extends Pane {

    /** Time a meteor needs to fall, in milliseconds (GridView shakes the board when it lands). */
    public static final double METEOR_FALL_MS = 480;
    /** Above this many nodes, decorative particles are skipped so the game stays smooth. */
    private static final int MAX_NODES = 450;
    /** Height of the UFO above the cell it aims at, in pixels. */
    private static final double UFO_HOVER = 52;
    /** Size of one cell in pixels. */
    private final int cell;
    /** Sprite cache. */
    private final SpriteManager sprites;
    /** Random numbers for decoration only (never used by the simulation). */
    private final Random rnd = new Random();
    /** Purple tint shown during a mana storm. */
    private final Rectangle stormTint;
    /** Green tint shown while the UFO is here. */
    private final Rectangle alienTint;
    /** Pulsing animation of the storm tint. */
    private final Timeline stormPulse;
    /** The UFO picture, or null when no UFO is here. */
    private ImageView ufo;

    // ------------------------------------------------------------------ delayed effects

    /** Explosion that waits until a fireball arrives (used with {@link #later}). */
    private class FireballImpact implements EventHandler<ActionEvent> {
        /** Centre x of the explosion. */
        private final double x;
        /** Centre y of the explosion. */
        private final double y;

        /**
         * @param x centre x
         * @param y centre y
         */
        FireballImpact(double x, double y) {
            this.x = x; // remember x
            this.y = y; // remember y
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            explosion(x, y, cell * 1.2, Color.ORANGE); // boom on impact
        }
    }

    /** Big blast and flying rocks that wait until a meteor lands (used with {@link #later}). */
    private class MeteorImpact implements EventHandler<ActionEvent> {
        /** Centre x of the impact. */
        private final double x;
        /** Centre y of the impact. */
        private final double y;

        /**
         * @param x centre x
         * @param y centre y
         */
        MeteorImpact(double x, double y) {
            this.x = x; // remember x
            this.y = y; // remember y
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            explosion(x, y, cell * 3.4, Color.ORANGERED); // big blast covering 3x3
            debris(x, y, 14, Color.rgb(90, 60, 40)); // rocks flying out
        }
    }

    /** UFO beam that waits until the UFO arrives above its target (used with {@link #later}). */
    private class BeamFire implements EventHandler<ActionEvent> {
        /** Target row. */
        private final int row;
        /** Target column. */
        private final int col;
        /** Beam radius in cells. */
        private final int radius;

        /**
         * @param row    target row
         * @param col    target column
         * @param radius beam radius in cells
         */
        BeamFire(int row, int col, int radius) {
            this.row = row; // remember the row
            this.col = col; // remember the column
            this.radius = radius; // remember the radius
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            fireBeam(row, col, radius); // fire on arrival
        }
    }

    /**
     * @param sprites sprite cache
     * @param cell    cell size in pixels
     * @param width   board width in pixels
     * @param height  board height in pixels
     */
    public EffectsLayer(SpriteManager sprites, int cell, double width, double height) {
        this.sprites = sprites; // remember the cache
        this.cell = cell; // remember the size
        setMouseTransparent(true); // clicks go through
        setPrefSize(width, height); // board size
        stormTint = new Rectangle(width, height, Color.rgb(123, 77, 255)); // purple
        stormTint.setOpacity(0); // hidden
        alienTint = new Rectangle(width, height, Color.rgb(60, 255, 120)); // green
        alienTint.setOpacity(0); // hidden
        getChildren().addAll(stormTint, alienTint); // tints stay at the bottom of this layer
        KeyFrame dim = new KeyFrame(Duration.ZERO, new KeyValue(stormTint.opacityProperty(), 0.06)); // faint
        KeyFrame bright = new KeyFrame(Duration.millis(900), new KeyValue(stormTint.opacityProperty(), 0.20)); // strong
        stormPulse = new Timeline(dim, bright); // pulse between the two
        stormPulse.setAutoReverse(true); // back and forth
        stormPulse.setCycleCount(Animation.INDEFINITE); // while the storm lasts
    }

    /** Removes every effect (new battle). */
    public void clear() {
        getChildren().clear(); // remove everything
        getChildren().addAll(stormTint, alienTint); // put only the tints back
        setStorm(false); // no storm
        alienTint.setOpacity(0); // no UFO tint
        ufo = null; // no UFO
    }

    // ------------------------------------------------------------------ helpers

    /**
     * @param col column
     * @return pixel x of the cell centre
     */
    public double cx(int col) {
        return col * (double) cell + cell / 2.0; // centre of the column
    }

    /**
     * @param row row
     * @return pixel y of the cell centre
     */
    public double cy(int row) {
        return row * (double) cell + cell / 2.0; // centre of the row
    }

    /** @return true when there are too many effects for more decoration */
    private boolean crowded() {
        return getChildren().size() > MAX_NODES; // too many nodes
    }

    /**
     * Runs a handler after a delay.
     *
     * @param delay   how long to wait
     * @param handler what to run when the time is up
     */
    public static void later(Duration delay, EventHandler<ActionEvent> handler) {
        if (delay.toMillis() <= 0) { // no waiting
            handler.handle(null); // run now
            return; // done
        }
        PauseTransition wait = new PauseTransition(delay); // timer
        wait.setOnFinished(handler); // then run
        wait.play(); // start
    }

    /**
     * Adds a node, plays its animation and removes the node when the animation ends.
     *
     * @param node      the effect node
     * @param animation its animation
     */
    private void playOnce(Node node, Animation animation) {
        getChildren().add(node); // show it
        animation.setOnFinished(new RemoveNode(this, node)); // remove when done
        animation.play(); // start
    }

    /**
     * @param path  sprite path
     * @param size  size in pixels
     * @param x     centre x
     * @param y     centre y
     * @return an image centred on a point
     */
    private ImageView image(String path, double size, double x, double y) {
        Image picture = sprites.get(path); // the picture
        ImageView view = new ImageView(picture); // shown on screen
        view.setFitWidth(size); // width
        view.setFitHeight(size); // height
        view.setLayoutX(x - size / 2); // centred
        view.setLayoutY(y - size / 2); // centred
        return view; // ready
    }

    /**
     * @param side army
     * @return its colour for effects
     */
    private static Color armyColor(Side side) {
        if (side == Side.KINGDOM) { // our army
            return Color.rgb(127, 176, 255); // blue
        }
        return Color.rgb(255, 138, 128); // red
    }

    /**
     * @param node     node to fade
     * @param duration fade length
     * @return a fade from the current opacity to zero
     */
    private static FadeTransition fadeOut(Node node, Duration duration) {
        FadeTransition fade = new FadeTransition(duration, node); // fade
        fade.setToValue(0); // invisible at the end
        return fade; // ready
    }

    // ------------------------------------------------------------------ combat

    /**
     * Sword or staff slash on the target cell.
     *
     * @param row  target row
     * @param col  target column
     * @param side attacker's army (colour)
     */
    public void slash(int row, int col, Side side) {
        if (crowded()) { // too busy
            return; // skip decoration
        }
        Arc arc = new Arc(cx(col), cy(row), cell * 0.55, cell * 0.55, 110, -140); // curved swoosh
        arc.setType(ArcType.OPEN); // just the curve
        arc.setFill(Color.TRANSPARENT); // no filling
        arc.setStroke(Color.WHITE); // bright edge
        arc.setStrokeWidth(3); // thick
        arc.setEffect(new DropShadow(6, armyColor(side))); // coloured glow
        RotateTransition turn = new RotateTransition(Duration.millis(220), arc); // sweep
        turn.setByAngle(-70); // swing
        FadeTransition fade = fadeOut(arc, Duration.millis(260)); // and fade
        ParallelTransition swing = new ParallelTransition(turn, fade); // swing and fade together
        playOnce(arc, swing); // show it
    }

    /**
     * Arrow flying from shooter to target.
     *
     * @param fromRow shooter row
     * @param fromCol shooter column
     * @param toRow   target row
     * @param toCol   target column
     * @param flight  flight time
     */
    public void arrow(int fromRow, int fromCol, int toRow, int toCol, Duration flight) {
        ImageView view = image("effects/arrow", cell * 0.9, cx(fromCol), cy(fromRow)); // the arrow
        double dx = cx(toCol) - cx(fromCol); // horizontal distance
        double dy = cy(toRow) - cy(fromRow); // vertical distance
        double angle = Math.toDegrees(Math.atan2(dy, dx)); // direction to the target
        view.setRotate(angle); // point at the target
        TranslateTransition fly = new TranslateTransition(flight, view); // flight
        fly.setToX(dx); // to the target
        fly.setToY(dy); // to the target
        fly.setInterpolator(Interpolator.LINEAR); // straight and steady
        playOnce(view, fly); // show it
    }

    /**
     * Fireball flying from caster to target, exploding on impact.
     *
     * @param fromRow caster row
     * @param fromCol caster column
     * @param toRow   target row
     * @param toCol   target column
     * @param flight  flight time
     */
    public void fireball(int fromRow, int fromCol, int toRow, int toCol, Duration flight) {
        double dx = cx(toCol) - cx(fromCol); // horizontal distance
        double dy = cy(toRow) - cy(fromRow); // vertical distance
        for (int k = 0; k < 3; k++) { // the ball plus two trailing embers
            if (k > 0 && crowded()) { // too busy for embers
                break; // only the ball
            }
            double size = cell * (0.9 - k * 0.25); // smaller behind
            ImageView ball = image("effects/fireball", size, cx(fromCol), cy(fromRow)); // fire
            ball.setOpacity(1.0 - k * 0.3); // fainter behind
            if (k == 0) { // the main ball glows
                ball.setEffect(new DropShadow(12, Color.ORANGE)); // orange glow
            }
            TranslateTransition fly = new TranslateTransition(flight, ball); // flight
            fly.setToX(dx); // to the target
            fly.setToY(dy); // to the target
            fly.setInterpolator(Interpolator.EASE_IN); // speeds up
            fly.setDelay(Duration.millis(k * 35)); // embers follow
            playOnce(ball, fly); // show it
        }
        FireballImpact impact = new FireballImpact(cx(toCol), cy(toRow)); // the explosion
        later(flight, impact); // boom on impact
    }

    /**
     * Meteor falling from the sky onto the target, with a big blast.
     *
     * @param toRow target row
     * @param toCol target column
     */
    public void meteor(int toRow, int toCol) {
        double size = cell * 1.6; // big rock
        ImageView rock = image("effects/meteor", size, cx(toCol) - 150, cy(toRow) - 210); // starts high up-left
        rock.setEffect(new DropShadow(18, Color.ORANGERED)); // burning glow
        rock.setScaleX(0.5); // far away = small
        rock.setScaleY(0.5); // far away = small
        Duration fall = Duration.millis(METEOR_FALL_MS); // fall time
        TranslateTransition drop = new TranslateTransition(fall, rock); // the fall
        drop.setToX(150); // to the target
        drop.setToY(210); // to the target
        drop.setInterpolator(Interpolator.EASE_IN); // accelerates
        ScaleTransition grow = new ScaleTransition(fall, rock); // closer = bigger
        grow.setToX(1.2); // full size
        grow.setToY(1.2); // full size
        ParallelTransition both = new ParallelTransition(drop, grow); // fall and grow together
        playOnce(rock, both); // show it
        MeteorImpact impact = new MeteorImpact(cx(toCol), cy(toRow)); // the blast
        later(fall, impact); // when it lands
    }

    /**
     * Fireball-style blast: glowing core plus a shock ring.
     *
     * @param x     centre x
     * @param y     centre y
     * @param size  final diameter in pixels
     * @param color blast colour
     */
    public void explosion(double x, double y, double size, Color color) {
        Circle core = new Circle(x, y, size / 2); // fire ball
        Stop hot = new Stop(0, Color.rgb(255, 250, 200, 0.95)); // white-hot centre
        Stop middle = new Stop(0.35, color.deriveColor(0, 1, 1, 0.85)); // coloured middle
        Stop edge = new Stop(1, Color.TRANSPARENT); // fading edge
        core.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE, hot, middle, edge)); // gradient
        core.setScaleX(0.2); // starts small
        core.setScaleY(0.2); // starts small
        ScaleTransition blow = new ScaleTransition(Duration.millis(260), core); // grows
        blow.setToX(1); // full size
        blow.setToY(1); // full size
        FadeTransition coreFade = fadeOut(core, Duration.millis(320)); // then fades
        SequentialTransition coreAnim = new SequentialTransition(blow, coreFade); // grow then fade
        playOnce(core, coreAnim); // show it
        if (crowded()) { // too busy
            return; // skip the ring
        }
        Circle ring = new Circle(x, y, size / 2); // shock wave
        ring.setFill(Color.TRANSPARENT); // hollow
        ring.setStroke(color.brighter()); // bright edge
        ring.setStrokeWidth(3); // thick
        ring.setScaleX(0.3); // starts small
        ring.setScaleY(0.3); // starts small
        ScaleTransition wave = new ScaleTransition(Duration.millis(420), ring); // expands
        wave.setToX(1.3); // past the blast
        wave.setToY(1.3); // past the blast
        FadeTransition ringFade = fadeOut(ring, Duration.millis(420)); // and fades
        ParallelTransition ringAnim = new ParallelTransition(wave, ringFade); // together
        playOnce(ring, ringAnim); // show it
    }

    /**
     * Small pieces flying outward from a point.
     *
     * @param x     centre x
     * @param y     centre y
     * @param count number of pieces
     * @param color piece colour
     */
    public void debris(double x, double y, int count, Color color) {
        for (int i = 0; i < count; i++) { // each piece
            if (crowded()) { // too busy
                break; // stop adding pieces
            }
            double size = 2 + rnd.nextDouble() * 4; // random size
            Rectangle piece = new Rectangle(x - size / 2, y - size / 2, size, size); // a chunk
            double shade = 0.8 + rnd.nextDouble() * 0.5; // slightly different brightness
            piece.setFill(color.deriveColor(0, 1, shade, 1)); // slightly different shades
            double angle = rnd.nextDouble() * Math.PI * 2; // random direction
            double dist = cell * (1 + rnd.nextDouble() * 1.8); // random distance
            Duration time = Duration.millis(450 + rnd.nextInt(300)); // random flight time
            TranslateTransition fly = new TranslateTransition(time, piece); // flight
            fly.setToX(Math.cos(angle) * dist); // outward
            fly.setToY(Math.sin(angle) * dist); // outward
            fly.setInterpolator(Interpolator.EASE_OUT); // slows down
            FadeTransition fade = fadeOut(piece, time); // and fades
            ParallelTransition anim = new ParallelTransition(fly, fade); // together
            playOnce(piece, anim); // show it
        }
    }

    /**
     * Green sparkles rising around a healer.
     *
     * @param row healer row
     * @param col healer column
     */
    public void heal(int row, int col) {
        for (int i = 0; i < 4; i++) { // a few sparkles
            if (crowded()) { // too busy
                break; // stop adding sparkles
            }
            double x = cx(col) + (rnd.nextDouble() - 0.5) * cell; // random spot around the healer
            double y = cy(row) + (rnd.nextDouble() - 0.3) * cell * 0.6; // random spot around the healer
            ImageView plus = image("effects/heal", cell * 0.45, x, y); // green plus
            plus.setEffect(new DropShadow(6, Color.LIGHTGREEN)); // glow
            TranslateTransition rise = new TranslateTransition(Duration.millis(700), plus); // float up
            rise.setByY(-cell * 1.1); // upwards
            rise.setDelay(Duration.millis(i * 90)); // one after another
            FadeTransition fade = fadeOut(plus, Duration.millis(700)); // and fade
            fade.setDelay(Duration.millis(i * 90)); // same delay
            ParallelTransition anim = new ParallelTransition(rise, fade); // together
            playOnce(plus, anim); // show it
        }
    }

    /**
     * Floating damage number.
     *
     * @param row    row of the unit hit
     * @param col    column of the unit hit
     * @param amount HP lost
     * @param color  text colour
     */
    public void damageNumber(int row, int col, int amount, Color color) {
        if (crowded()) { // too busy
            return; // skip
        }
        Text text = new Text("-" + amount); // e.g. "-23"
        int fontSize = 12; // normal hits
        if (amount >= 20) { // big hit
            fontSize = 15; // big hits look bigger
        }
        text.setFont(Font.font("Segoe UI", FontWeight.BOLD, fontSize)); // bold font
        text.setFill(color); // colour
        text.setStroke(Color.rgb(20, 10, 10)); // dark outline for readability
        text.setStrokeWidth(0.8); // thin outline
        double jitter = (rnd.nextDouble() - 0.5) * 8; // a little random so numbers do not stack
        text.setX(cx(col) - 8 + jitter); // horizontal position
        text.setY(cy(row) - cell * 0.3); // above the head
        TranslateTransition rise = new TranslateTransition(Duration.millis(750), text); // float up
        rise.setByY(-cell * 0.9); // upwards
        rise.setInterpolator(Interpolator.EASE_OUT); // slows down
        FadeTransition fade = fadeOut(text, Duration.millis(750)); // fade
        fade.setDelay(Duration.millis(250)); // stay readable first
        ParallelTransition anim = new ParallelTransition(rise, fade); // together
        playOnce(text, anim); // show it
    }

    /**
     * A ghost rising from a fallen soldier.
     *
     * @param row row
     * @param col column
     */
    public void soul(int row, int col) {
        if (crowded()) { // too busy
            return; // skip
        }
        ImageView ghost = image("effects/soul", cell * 0.8, cx(col), cy(row)); // ghost
        ghost.setOpacity(0.85); // see-through
        TranslateTransition rise = new TranslateTransition(Duration.millis(1300), ghost); // float up
        rise.setByY(-cell * 2); // upwards
        TranslateTransition sway = new TranslateTransition(Duration.millis(325), ghost); // side to side
        sway.setByX(4); // small sway
        sway.setAutoReverse(true); // back
        sway.setCycleCount(4); // a few times
        FadeTransition fade = fadeOut(ghost, Duration.millis(1300)); // and fade
        ParallelTransition anim = new ParallelTransition(rise, sway, fade); // all together
        playOnce(ghost, anim); // show it
    }

    /**
     * Pillar of light where new soldiers appear.
     *
     * @param row  row
     * @param col  column
     * @param side army (colour)
     */
    public void spawnPillar(int row, int col, Side side) {
        if (crowded()) { // too busy
            return; // skip
        }
        Color c = armyColor(side); // army colour
        Rectangle beam = new Rectangle(col * (double) cell + 3, (row - 2) * (double) cell, cell - 6, cell * 3.0); // tall beam
        Stop top = new Stop(0, Color.TRANSPARENT); // invisible at the top
        Stop bottom = new Stop(1, c.deriveColor(0, 1, 1.2, 0.85)); // bright at the ground
        beam.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, top, bottom)); // gradient
        beam.setScaleY(0.1); // starts flat
        ScaleTransition up = new ScaleTransition(Duration.millis(220), beam); // shoots up
        up.setToY(1); // full height
        FadeTransition fade = fadeOut(beam, Duration.millis(450)); // then fades
        SequentialTransition anim = new SequentialTransition(up, fade); // one after the other
        playOnce(beam, anim); // show it
    }

    // ------------------------------------------------------------------ disasters

    /**
     * Earthquake dust and rocks falling into the new hole.
     *
     * @param row    centre row
     * @param col    centre column
     * @param radius area radius in cells
     */
    public void quakeDust(int row, int col, int radius) {
        double x = cx(col); // centre x
        double y = cy(row); // centre y
        debris(x, y, 26, Color.rgb(120, 90, 60)); // dust and stones thrown out
        for (int i = 0; i < 10; i++) { // rocks sliding into the hole
            if (crowded()) { // too busy
                break; // stop adding rocks
            }
            double angle = rnd.nextDouble() * Math.PI * 2; // from a random side
            double dist = cell * (radius + 0.8); // from the rim
            double size = 3 + rnd.nextDouble() * 4; // rock size
            double startX = x + Math.cos(angle) * dist; // on the rim
            double startY = y + Math.sin(angle) * dist; // on the rim
            Rectangle rock = new Rectangle(startX, startY, size, size); // rock
            rock.setFill(Color.rgb(110, 105, 100)); // grey stone
            Duration time = Duration.millis(700 + rnd.nextInt(400)); // random fall time
            TranslateTransition fall = new TranslateTransition(time, rock); // slide in
            fall.setToX(-Math.cos(angle) * dist); // towards the centre
            fall.setToY(-Math.sin(angle) * dist); // towards the centre
            fall.setInterpolator(Interpolator.EASE_IN); // falls faster and faster
            ScaleTransition shrink = new ScaleTransition(time, rock); // disappears into the dark
            shrink.setToX(0.1); // tiny
            shrink.setToY(0.1); // tiny
            ParallelTransition anim = new ParallelTransition(fall, shrink); // together
            playOnce(rock, anim); // show it
        }
    }

    /**
     * Flood surge: rings of water rushing out from the river, with big splashes.
     *
     * @param row    source row
     * @param col    source column
     * @param radius flood radius in cells
     */
    public void floodSurge(int row, int col, int radius) {
        double x = cx(col); // centre x
        double y = cy(row); // centre y
        for (int w = 0; w < 3; w++) { // three waves
            Circle wave = new Circle(x, y, cell * (radius + 0.5)); // wave front
            wave.setFill(Color.rgb(60, 140, 230, 0.18)); // water
            wave.setStroke(Color.rgb(210, 235, 255, 0.9)); // white foam edge
            wave.setStrokeWidth(5); // thick foam
            wave.setScaleX(0.1); // starts at the river
            wave.setScaleY(0.1); // starts at the river
            ScaleTransition rush = new ScaleTransition(Duration.millis(700), wave); // rushes out
            rush.setToX(1.15); // past the flood edge
            rush.setToY(1.15); // past the flood edge
            rush.setInterpolator(Interpolator.EASE_OUT); // fast then slow
            FadeTransition fade = fadeOut(wave, Duration.millis(900)); // and fades
            ParallelTransition anim = new ParallelTransition(rush, fade); // together
            anim.setDelay(Duration.millis(w * 180)); // waves one after another
            playOnce(wave, anim); // show it
        }
        for (int i = 0; i < 18; i++) { // big splashes
            if (crowded()) { // too busy
                break; // stop adding splashes
            }
            double sx = x + (rnd.nextDouble() - 0.5) * cell * radius * 2; // random spot in the flood
            double sy = y + (rnd.nextDouble() - 0.5) * cell * radius * 2; // random spot in the flood
            double size = cell * (0.7 + rnd.nextDouble() * 0.6); // random size
            int delay = rnd.nextInt(500); // random start time
            splashAt(sx, sy, size, delay); // splash
        }
    }

    /**
     * A splash of water on a flooded cell (called often while a flood lasts).
     *
     * @param row row
     * @param col column
     */
    public void splash(int row, int col) {
        if (crowded()) { // too busy
            return; // skip
        }
        double x = col * (double) cell + rnd.nextDouble() * cell; // random spot in the cell
        double y = row * (double) cell + rnd.nextDouble() * cell; // random spot in the cell
        double size = cell * (0.5 + rnd.nextDouble() * 0.5); // random size
        splashAt(x, y, size, 0); // splash
    }

    /**
     * @param x       centre x
     * @param y       centre y
     * @param size    splash size
     * @param delayMs start delay
     */
    private void splashAt(double x, double y, double size, int delayMs) {
        ImageView drop = image("effects/splash", size, x, y); // water drops
        drop.setScaleX(0.3); // starts small
        drop.setScaleY(0.3); // starts small
        ScaleTransition pop = new ScaleTransition(Duration.millis(280), drop); // jumps up
        pop.setToX(1); // full size
        pop.setToY(1); // full size
        TranslateTransition jump = new TranslateTransition(Duration.millis(280), drop); // jumps up
        jump.setByY(-size * 0.4); // a little up
        ParallelTransition up = new ParallelTransition(pop, jump); // together
        FadeTransition fade = fadeOut(drop, Duration.millis(260)); // then fades
        SequentialTransition anim = new SequentialTransition(up, fade); // one after the other
        anim.setDelay(Duration.millis(delayMs)); // start later
        playOnce(drop, anim); // show it
    }

    /** @param on true while a mana storm is active */
    public void setStorm(boolean on) {
        boolean running = stormPulse.getStatus() == Animation.Status.RUNNING; // pulsing now?
        if (on && !running) { // storm starts
            stormPulse.play(); // pulse
        } else if (!on && running) { // storm ends
            stormPulse.stop(); // stop pulsing
            stormTint.setOpacity(0); // hide
        }
    }

    /** @return true while the storm tint is pulsing */
    public boolean isStorm() {
        return stormPulse.getStatus() == Animation.Status.RUNNING; // value
    }

    /** A purple lightning bolt somewhere over the board (called at random during a storm). */
    public void lightning() {
        if (crowded()) { // too busy
            return; // skip
        }
        double x = rnd.nextDouble() * getPrefWidth(); // random column of sky
        double y = 0; // from the top
        Polyline bolt = new Polyline(); // jagged line
        double endY = getPrefHeight() * (0.3 + rnd.nextDouble() * 0.6); // how far down it reaches
        while (y < endY) { // build the zig-zag
            bolt.getPoints().add(x); // next corner (x)
            bolt.getPoints().add(y); // next corner (y)
            x += (rnd.nextDouble() - 0.5) * cell * 1.6; // zig or zag
            y += cell * (0.5 + rnd.nextDouble() * 0.8); // downwards
        }
        bolt.setStroke(Color.rgb(230, 210, 255)); // bright purple-white
        bolt.setStrokeWidth(2.5); // thick
        bolt.setEffect(new DropShadow(14, Color.rgb(170, 110, 255))); // purple glow
        FadeTransition flash = fadeOut(bolt, Duration.millis(260)); // quick flash
        playOnce(bolt, flash); // show it
    }

    // ------------------------------------------------------------------ aliens

    /**
     * The UFO flies in from the top of the screen.
     *
     * @param row row it aims at
     * @param col column it aims at
     */
    public void ufoArrive(int row, int col) {
        if (ufo != null) { // already here
            return; // keep it
        }
        double w = cell * 3.2; // UFO width
        Image saucer = sprites.get("effects/ufo"); // the saucer picture
        ufo = new ImageView(saucer); // the saucer
        ufo.setFitWidth(w); // width
        ufo.setFitHeight(w / 2); // height (2:1 picture)
        ufo.setLayoutX(-w / 2); // translate = centre x
        ufo.setLayoutY(-w / 4); // translate = centre y
        ufo.setEffect(new DropShadow(20, Color.rgb(90, 255, 140))); // eerie green glow
        ufo.setTranslateX(cx(col)); // above its first target
        ufo.setTranslateY(-cell * 3.0); // off the top of the screen
        getChildren().add(ufo); // show it
        TranslateTransition in = new TranslateTransition(Duration.millis(900), ufo); // fly in
        in.setToY(cy(row) - UFO_HOVER); // hover above the target
        in.setInterpolator(Interpolator.EASE_OUT); // slow down at the end
        in.play(); // start
        FadeTransition tint = new FadeTransition(Duration.millis(900), alienTint); // green sky
        tint.setToValue(0.10); // light tint
        tint.play(); // start
    }

    /**
     * The UFO moves over a cell and fires its tractor beam and lasers.
     *
     * @param row    centre row
     * @param col    centre column
     * @param radius beam radius in cells
     */
    public void ufoBeam(int row, int col, int radius) {
        if (ufo == null) { // beam without arrival (should not happen)
            ufoArrive(row, col); // bring it in first
        }
        TranslateTransition move = new TranslateTransition(Duration.millis(300), ufo); // fly to the spot
        move.setToX(cx(col)); // above the column
        move.setToY(cy(row) - UFO_HOVER); // above the row
        move.play(); // start
        BeamFire beam = new BeamFire(row, col, radius); // the beam
        later(Duration.millis(300), beam); // fire on arrival
    }

    /**
     * @param row    centre row
     * @param col    centre column
     * @param radius beam radius in cells
     */
    private void fireBeam(int row, int col, int radius) {
        double topY = cy(row) - UFO_HOVER + cell * 0.6; // bottom of the saucer
        double half = cell * (radius + 0.5); // half the beam width on the ground
        double groundY = cy(row) + cell * (radius + 0.5); // bottom of the beam area
        double centerX = cx(col); // middle of the beam
        Polygon beam = new Polygon(centerX - cell * 0.5, topY, centerX + cell * 0.5, topY,
                centerX + half, groundY, centerX - half, groundY); // cone of light
        Stop top = new Stop(0, Color.rgb(140, 255, 170, 0.75)); // bright under the UFO
        Stop bottom = new Stop(1, Color.rgb(90, 255, 140, 0.15)); // faint on the ground
        beam.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, top, bottom)); // fades downwards
        beam.setOpacity(0); // starts hidden
        FadeTransition on = new FadeTransition(Duration.millis(150), beam); // switches on
        on.setToValue(1); // visible
        PauseTransition hold = new PauseTransition(Duration.millis(450)); // stays on
        FadeTransition off = fadeOut(beam, Duration.millis(300)); // switches off
        SequentialTransition anim = new SequentialTransition(on, hold, off); // on, wait, off
        playOnce(beam, anim); // show it
        for (int i = 0; i < 4; i++) { // laser zaps
            if (crowded()) { // too busy
                break; // stop adding lasers
            }
            double tx = centerX + (rnd.nextDouble() - 0.5) * half * 2; // random spot in the beam
            double ty = cy(row) + (rnd.nextDouble() - 0.5) * half * 2; // random spot in the beam
            Line laser = new Line(centerX, topY, tx, ty); // laser line
            laser.setStroke(Color.rgb(120, 255, 120)); // green
            laser.setStrokeWidth(2); // thin
            laser.setEffect(new DropShadow(8, Color.LIME)); // glow
            FadeTransition zap = fadeOut(laser, Duration.millis(220)); // quick flash
            zap.setDelay(Duration.millis(100 + i * 80)); // one after another
            playOnce(laser, zap); // show it
        }
    }

    /** @return pixel y of the UFO, or 0 when there is none */
    public double ufoY() {
        if (ufo == null) { // no UFO
            return 0; // nothing above the board
        }
        return ufo.getTranslateY(); // its height
    }

    /** The UFO flies off the top of the screen. */
    public void ufoLeave() {
        if (ufo == null) { // nothing to send away
            return; // done
        }
        ImageView leaving = ufo; // the saucer
        ufo = null; // gone from now on
        TranslateTransition away = new TranslateTransition(Duration.millis(900), leaving); // fly away
        away.setByY(-getPrefHeight()); // up and out
        away.setByX(cell * 6); // and sideways
        away.setInterpolator(Interpolator.EASE_IN); // speeds up
        away.setOnFinished(new RemoveNode(this, leaving)); // remove when gone
        away.play(); // start
        FadeTransition tint = new FadeTransition(Duration.millis(900), alienTint); // sky back to normal
        tint.setToValue(0); // no tint
        tint.play(); // start
    }
}
