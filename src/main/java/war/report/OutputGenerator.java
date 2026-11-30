package war.report;

import war.policies.PolicySet;
import war.sim.Scenario;
import war.sim.Simulation;

import java.io.File;

/**
 * Creates the 10 Phase 2 output files.
 * Each file = one program run with its own seed: a full Phase 2 battle (same format as
 * Phase 1), its comparison with the baseline, and the campaign over all scenarios.
 *
 * @author Engineer 4
 */
public class OutputGenerator {

    /** Number of output files to generate. */
    public static final int RUNS = 10;

    /** Creates a new OutputGenerator. */
    public OutputGenerator() {
        super(); // nothing extra to set up
    }

    /**
     * Writes output/phase2_run01.txt ... phase2_run10.txt and prints a summary table.
     *
     * @param baseSeed seed of run 1 (run i uses baseSeed + i - 1)
     * @param folder   output folder
     */
    public static void generate(long baseSeed, File folder) {
        TextTable summary = new TextTable(new String[]{"Run", "Seed", "Featured scenario", "Single battle improvement %",
                "Campaign baseline loss %", "Campaign Phase 2 loss %", "Campaign improvement %"},
                new int[]{3, 6, 17, 27, 24, 23, 22}); // summary columns
        Scenario[] scenarios = Scenario.values(); // every scenario
        for (int run = 1; run <= RUNS; run++) { // ten runs
            long seed = baseSeed + run - 1; // this run's seed
            Scenario featured = scenarios[(run - 1) % scenarios.length]; // rotate scenarios
            String scenarioName = featured.getDisplayName(); // e.g. "Open Field"
            ReportWriter file = new ReportWriter(false); // file only, no console echo
            file.line("Grid War Simulation - Phase 2 output file, run " + run + " of " + RUNS); // title
            file.blank(); // spacing

            // PART A: one full Phase 2 battle
            PolicySet improved = PolicySet.improved(); // Phase 2 policies
            Simulation sim = new Simulation(featured, seed, improved); // Phase 2 battle
            BattleReport report = new BattleReport(file); // same tables as Phase 1
            report.writeHeader(sim, "PART A - Phase 2 battle (" + scenarioName + ")"); // heading
            while (!sim.isFinished()) { // the battle
                sim.runStep(); // one minute, same order as the main loop
                report.writeStep(sim); // rows and events
            }
            report.writeSummary(sim); // end tables

            // PART B: the same battle with every policy set
            FactorAnalysis analysis = new FactorAnalysis(file); // comparison writer
            RunResult[] results = FactorAnalysis.compare(featured, seed); // same start, five policy sets
            analysis.writeComparison("PART B - This single battle, Phase 1 vs Phase 2 (" + scenarioName
                    + "). One battle is noisy: see PART C for the reliable average.",
                    results); // comparison table

            // PART C: every scenario, several battles each
            file.line("PART C - Every scenario, " + FactorAnalysis.BATTLES_PER_SCENARIO + " battles each"); // heading
            CampaignResult campaign = analysis.writeCampaign(seed); // campaign tables
            double baseLoss = results[0].getLossPercent(); // Phase 1 loss of the featured battle
            double newLoss = results[results.length - 1].getLossPercent(); // Phase 2 loss of the featured battle
            double featuredImp = FactorAnalysis.improvement(baseLoss, newLoss); // featured battle improvement
            file.line("IMPROVEMENT FROM PHASE 1 TO PHASE 2 (campaign, seed " + seed + "): "
                    + BattleReport.fmt(campaign.getImprovement()) + "%"); // the headline number

            String name = String.format("phase2_run%02d.txt", run); // file name, e.g. phase2_run03.txt
            File outputFile = new File(folder, name); // the file inside the output folder
            file.save(outputFile); // write the file

            String[] row = new String[7]; // one text per column
            row[0] = String.valueOf(run); // run number
            row[1] = String.valueOf(seed); // seed
            row[2] = scenarioName; // featured scenario
            row[3] = BattleReport.fmt(featuredImp); // single battle improvement
            row[4] = BattleReport.fmt(campaign.getBaselineLoss()); // campaign baseline
            row[5] = BattleReport.fmt(campaign.getImprovedLoss()); // campaign Phase 2
            row[6] = BattleReport.fmt(campaign.getImprovement()); // campaign improvement
            summary.addRow(row); // summary row
            System.out.println("Saved " + outputFile); // progress
        }
        System.out.println(); // spacing
        System.out.println("SUMMARY OF THE 10 RUNS"); // title
        System.out.println(summary.render()); // the table
    }
}
