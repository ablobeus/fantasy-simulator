package war.sim;

import war.army.Army;
import war.army.Side;
import war.events.Earthquake;
import war.events.EventManager;
import war.events.Flood;
import war.events.Reinforcement;
import war.policies.PolicySet;
import war.report.ReportWriter;
import war.world.Grid;

import java.util.List;
import java.util.Scanner;

/**
 * All keyboard interaction: the start menu and the commander options that pause the main loop.
 * In automatic mode (command-line arguments) it never waits for the keyboard.
 *
 * @author Engineer 3
 */
public class ConsoleMenu {

    /** Keyboard reader, or null in automatic mode. */
    private final Scanner in;
    /** Command-line answers in automatic mode, or null. */
    private final String[] args;
    /** True once the user chose to run to the end without pauses. */
    private boolean runToEnd;
    /** Report that also records the commander's changes (may be null). */
    private ReportWriter report;

    /**
     * Interactive menu: every answer is typed on the keyboard.
     *
     * @param in keyboard reader
     */
    public ConsoleMenu(Scanner in) {
        this.in = in; // keyboard
        this.args = null; // no command-line answers
        this.runToEnd = false; // pause for the commander
    }

    /**
     * Automatic menu: every answer comes from the command line, nothing is typed.
     *
     * @param args mode, scenario, seed (e.g. "phase1 RIVER_VALLEY 7")
     */
    public ConsoleMenu(String[] args) {
        this.in = null; // no keyboard
        this.args = args; // command-line answers
        this.runToEnd = true; // automatic mode never pauses
    }

    /** @param report report that should record the commander's changes */
    public void attachReport(ReportWriter report) {
        this.report = report; // remember the report
    }

    /** @return chosen mode: 1 Phase 1, 2 Phase 2, 3 factor analysis, 4 ten files, 0 exit */
    public int askMode() {
        if (args != null) { // automatic mode
            String word = args[0].toLowerCase(); // mode word
            if (word.equals("phase1")) { // Phase 1 battle
                return 1; // option 1
            } else if (word.equals("phase2")) { // Phase 2 battle
                return 2; // option 2
            } else if (word.equals("factors")) { // factor analysis
                return 3; // option 3
            } else if (word.equals("files")) { // ten output files
                return 4; // option 4
            } else { // unknown word
                return 0; // exit
            }
        }
        System.out.println("==========================================="); // banner
        System.out.println(" Grid War Simulation (Swords & Magic)"); // title
        System.out.println("==========================================="); // banner
        System.out.println(" 1  Phase 1: watch one battle (the problem)"); // option 1
        System.out.println(" 2  Phase 2: watch one battle (the solution)"); // option 2
        System.out.println(" 3  Phase 2: factor analysis on all scenarios"); // option 3
        System.out.println(" 4  Phase 2: generate the 10 output files"); // option 4
        System.out.println(" 0  Exit"); // option 0
        return readInt("Choose: ", 0, 4, 1); // read the choice
    }

    /** @return chosen scenario */
    public Scenario askScenario() {
        Scenario[] all = Scenario.values(); // every scenario
        if (args != null) { // automatic mode
            if (args.length > 1) { // a scenario name was given
                String name = args[1].toUpperCase(); // e.g. "RIVER_VALLEY"
                return Scenario.valueOf(name); // the matching scenario
            }
            return Scenario.OPEN_FIELD; // default scenario
        }
        for (int i = 0; i < all.length; i++) { // list them
            System.out.println(" " + (i + 1) + "  " + all[i].getDisplayName() + " - " + all[i].getDescription()); // one line
        }
        int choice = readInt("Scenario (1-" + all.length + "): ", 1, all.length, 1); // read the choice
        return all[choice - 1]; // menu numbers start at 1, arrays at 0
    }

    /** @return chosen seed (Enter = random) */
    public long askSeed() {
        if (args != null) { // automatic mode
            int index = 1; // "factors 5": the seed is the second word
            if (args.length > 2) { // "phase1 SIEGE 3": the seed is the third word
                index = 2; // seed position
            }
            if (args.length > index) { // a seed was given
                return Long.parseLong(args[index]); // from arguments
            }
            return 1L; // default seed
        }
        System.out.print("Seed (Enter = random): "); // prompt
        String text = readLine(); // the answer
        text = text.trim(); // ignore spaces
        if (text.isEmpty()) { // no seed given
            long seed = System.currentTimeMillis() % 100000; // random-looking seed
            System.out.println("Using seed " + seed); // tell the user
            return seed; // use it
        }
        try { // the user may type letters
            return Long.parseLong(text); // the typed seed
        } catch (NumberFormatException e) { // not a number
            System.out.println("Not a number, using seed 1"); // explain
            return 1L; // safe default
        }
    }

    /**
     * Pauses the main loop every PAUSE_INTERVAL minutes and lets the commander change things.
     *
     * @param sim the running battle
     */
    public void pauseIfDue(Simulation sim) {
        if (runToEnd || sim.getStep() % Config.PAUSE_INTERVAL != 0) { // not a pause step
            return; // keep going
        }
        boolean waiting = true; // stay in the menu until "continue"
        while (waiting) { // menu loop
            printOptions(sim); // show the choices
            String choice = readLine(); // the answer
            choice = choice.trim(); // ignore spaces
            choice = choice.toLowerCase(); // ignore capital letters
            waiting = handleChoice(choice, sim); // apply it
        }
    }

    /** @param sim the running battle */
    private void printOptions(Simulation sim) {
        Army k = sim.getArmy(Side.KINGDOM); // our army
        PolicySet p = k.getPolicies(); // its current policies
        System.out.println("--- Minute " + sim.getStep() + ": commander options ---"); // title
        System.out.println(" [Enter] continue   [r] run to the end   [g] show battlefield map"); // flow options
        System.out.println(" [t] triage healing " + onOff(p.isTriage())
                + "   [m] mana rationing " + onOff(p.isRationedMana())
                + "   [w] terrain-aware moving " + onOff(p.isTerrainAware())); // policy toggles
        System.out.println(" [e] earthquake now   [f] flood now   [k] Kingdom reinforcement   [h] Horde reinforcement"); // events
        System.out.print("> "); // prompt
    }

    /**
     * @param choice typed option
     * @param sim    the running battle
     * @return true to stay in the menu, false to continue the battle
     */
    private boolean handleChoice(String choice, Simulation sim) {
        Army k = sim.getArmy(Side.KINGDOM); // our army
        PolicySet p = k.getPolicies(); // its current policies
        EventManager events = sim.getEventManager(); // can force events
        if (choice.equals("")) { // Enter
            return false; // continue the battle
        } else if (choice.equals("r")) { // run to the end
            runToEnd = true; // no more pauses
            return false; // continue the battle
        } else if (choice.equals("g")) { // print the map
            Grid grid = sim.getGrid(); // the battlefield
            String map = grid.toConsoleString(); // the map as text
            System.out.print(map); // show it
        } else if (choice.equals("t")) { // switch healing order
            PolicySet changed = p.toggleTriage(); // triage on/off
            changePolicies(sim, changed); // apply it
        } else if (choice.equals("m")) { // switch mana use
            PolicySet changed = p.toggleMana(); // rationing on/off
            changePolicies(sim, changed); // apply it
        } else if (choice.equals("w")) { // switch movement
            PolicySet changed = p.toggleMovement(); // terrain-aware on/off
            changePolicies(sim, changed); // apply it
        } else if (choice.equals("e")) { // force a quake
            Earthquake quake = new Earthquake(); // new quake
            events.start(quake, sim); // shake now
        } else if (choice.equals("f")) { // force a flood
            Flood flood = new Flood(); // new flood
            events.start(flood, sim); // flood now
        } else if (choice.equals("k")) { // Kingdom wave
            Reinforcement wave = new Reinforcement(Side.KINGDOM); // new Kingdom wave
            events.start(wave, sim); // arrive now
        } else if (choice.equals("h")) { // Horde wave
            Reinforcement wave = new Reinforcement(Side.HORDE); // new Horde wave
            events.start(wave, sim); // arrive now
        } else { // typo
            System.out.println("Unknown option"); // explain
        }
        printNewEvents(sim); // show any event just forced
        return true; // stay in the menu
    }

    /**
     * Applies new Kingdom policies and logs the change.
     *
     * @param sim         the running battle
     * @param newPolicies the new choices
     */
    private void changePolicies(Simulation sim, PolicySet newPolicies) {
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        kingdom.setPolicies(newPolicies); // switch the policy objects
        sim.log("Commander changed Kingdom policies to: " + newPolicies.label()); // record the decision
    }

    /** @param sim the running battle; shows the line logged by the last option (screen and file) */
    private void printNewEvents(Simulation sim) {
        List<String> log = sim.getFullLog(); // every event line
        int size = log.size(); // number of log lines
        if (size == 0) { // nothing logged yet
            return; // nothing to show
        }
        String last = log.get(size - 1); // newest line
        if (!last.startsWith("[min " + sim.getStep() + "]")) { // not from this minute
            return; // nothing new to show
        }
        String line = "|   >> " + last; // same style as the step table
        if (report != null) { // a report is attached
            report.line(line); // screen and file
        } else { // no report
            System.out.println(line); // screen only
        }
    }

    /**
     * @param prompt   question
     * @param min      lowest allowed
     * @param max      highest allowed
     * @param fallback value used for empty or wrong input
     * @return the number typed
     */
    private int readInt(String prompt, int min, int max, int fallback) {
        System.out.print(prompt); // ask
        String text = readLine(); // the answer
        text = text.trim(); // ignore spaces
        try { // the user may type letters
            int value = Integer.parseInt(text); // parse the answer
            if (value >= min && value <= max) { // inside the allowed range
                return value; // use it
            }
            return fallback; // out of range: safe default
        } catch (NumberFormatException e) { // not a number
            return fallback; // safe default
        }
    }

    /** @return the next typed line, or "" when input has ended (then the battle runs to the end) */
    private String readLine() {
        if (in == null || !in.hasNextLine()) { // no keyboard input left
            runToEnd = true; // never block again
            return ""; // treat as Enter
        }
        return in.nextLine(); // the typed line
    }

    /**
     * @param on a flag
     * @return "(ON)" or "(OFF)"
     */
    private static String onOff(boolean on) {
        if (on) { // switched on
            return "(ON)"; // label
        }
        return "(OFF)"; // label
    }
}
