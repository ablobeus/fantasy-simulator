package war.sim;

import war.policies.PolicySet;
import war.report.BattleReport;
import war.report.FactorAnalysis;
import war.report.OutputGenerator;
import war.report.ReportWriter;
import war.report.RunResult;

import java.io.File;
import java.util.Locale;
import java.util.Scanner;

/**
 * Entry point of the console simulation. The main method holds the main loop (the engine);
 * every detailed task is a method of another class, called one per line.
 * <p>
 * Interactive: {@code java war.sim.Main}<br>
 * Automatic:   {@code java war.sim.Main phase1 RIVER_VALLEY 7}, {@code phase2 SIEGE 3},
 * {@code factors 5}, {@code files 1}
 *
 * @author Engineer 3
 */
public final class Main {

    /** Folder where every output text file is saved. */
    private static final File OUTPUT = new File("output");

    /** Private constructor: this class only holds the main method. */
    private Main() {
    }

    /**
     * Runs the simulation.
     *
     * @param args empty for the menu, or mode/scenario/seed for automatic runs
     */
    public static void main(String[] args) {
        ConsoleMenu menu; // asks the user (or reads the arguments)
        if (args.length > 0) { // arguments were given
            menu = new ConsoleMenu(args); // automatic mode
        } else { // no arguments
            Scanner keyboard = new Scanner(System.in); // read from the keyboard
            menu = new ConsoleMenu(keyboard); // interactive mode
        }
        int mode = menu.askMode(); // what to run
        if (mode == 0) { // exit chosen
            return; // end the program
        }
        if (mode == 3) { // factor analysis
            long seed = menu.askSeed(); // repeatable randomness
            runFactorAnalysis(seed); // all scenarios, five policy sets
            return; // done
        }
        if (mode == 4) { // ten output files
            long seed = menu.askSeed(); // repeatable randomness
            OutputGenerator.generate(seed, OUTPUT); // write the files
            return; // done
        }
        boolean phase2 = (mode == 2); // which phase to watch
        Scenario scenario = menu.askScenario(); // map and events
        long seed = menu.askSeed(); // repeatable randomness
        PolicySet policies; // Kingdom processes
        String title; // report title
        String fileStart; // beginning of the file name
        if (phase2) { // Phase 2: the solution
            policies = PolicySet.improved(); // all new processes
            title = "PHASE 2 - PROBLEM SOLVING"; // title
            fileStart = "phase2_"; // file name start
        } else { // Phase 1: the problem
            policies = PolicySet.baseline(); // all old processes
            title = "PHASE 1 - PROBLEM SIMULATION"; // title
            fileStart = "phase1_"; // file name start
        }
        Simulation sim = new Simulation(scenario, seed, policies); // build the battle
        ReportWriter out = new ReportWriter(true); // console + file
        BattleReport report = new BattleReport(out); // table writer
        menu.attachReport(out); // commander changes go into the file too
        report.writeHeader(sim, title); // title

        // ======================== MAIN LOOP: 1 iteration = 1 battle minute ========================
        while (!sim.isFinished()) { // until an army is destroyed, a camp falls or time runs out
            sim.rollEvents(); // 1. random events start (reinforcements, quakes, floods, storms)
            sim.updateEvents(); // 2. running events count down; finished ones are undone
            sim.applyEnvironment(); // 3. units in floods or cracks lose HP
            sim.armiesAct(); // 4. every unit retreats, recharges, moves or attacks
            sim.admitWounded(); // 5. wounded units reaching camp join the healing queue
            sim.runHealing(); // 6. healers treat patients in the policy's order
            sim.bleedQueues(); // 7. critical patients still waiting lose HP
            sim.regenerateMana(); // 8. casters regain mana (faster at the camp well)
            sim.removeDead(); // 9. dead units leave their armies
            sim.recordStep(); // 10. store this minute's numbers
            report.writeStep(sim); // 11. print events and the table row
            menu.pauseIfDue(sim); // 12. commander options every few minutes
            sim.checkEndConditions(); // 13. is the battle over?
            sim.advanceClock(); // 14. next minute
        }
        // ==========================================================================================

        report.writeSummary(sim); // end-of-battle tables and diagnosis
        if (phase2) { // Phase 2 also shows the improvement
            writeImprovement(out, scenario, seed); // same start, Phase 1 vs Phase 2
        }
        String name = fileStart + scenario.name() + "_seed" + seed + ".txt"; // file name
        File file = new File(OUTPUT, name); // the file inside the output folder
        boolean saved = out.save(file); // write the file
        if (saved) { // the file was written
            System.out.println("Saved " + file); // tell the user
        }
    }

    /**
     * Re-runs the same starting battle with the Phase 1 and Phase 2 policies and prints the improvement.
     *
     * @param out      report writer
     * @param scenario the scenario
     * @param seed     the seed
     */
    private static void writeImprovement(ReportWriter out, Scenario scenario, long seed) {
        RunResult[] results = FactorAnalysis.compare(scenario, seed); // five runs from one deep-copied start
        FactorAnalysis analysis = new FactorAnalysis(out); // table writer
        analysis.writeComparison("Same start, each policy change alone and together", results); // table
        double base = results[0].getLossPercent(); // Phase 1 loss
        double improved = results[results.length - 1].getLossPercent(); // Phase 2 loss
        double percent = FactorAnalysis.improvement(base, improved); // how much better
        String headline = String.format(Locale.US,
                "IMPROVEMENT: Kingdom losses %.1f%% -> %.1f%% = %.1f%% better", base, improved, percent); // text
        out.line(headline); // headline
    }

    /**
     * Menu option 3: all scenarios, five policy sets each, plus the factor ranking.
     *
     * @param seed the seed
     */
    private static void runFactorAnalysis(long seed) {
        ReportWriter out = new ReportWriter(true); // console + file
        FactorAnalysis analysis = new FactorAnalysis(out); // table writer
        analysis.writeAllScenarios(seed); // tables and ranking
        File file = new File(OUTPUT, "factor_analysis_seed" + seed + ".txt"); // file name
        boolean saved = out.save(file); // write the file
        if (saved) { // the file was written
            System.out.println("Saved " + file); // tell the user
        }
    }
}
