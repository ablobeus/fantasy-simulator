package war.report;

/**
 * Totals of one campaign (all scenarios, one seed): baseline vs full Phase 2 loss %.
 *
 * @author Engineer 4
 */
public class CampaignResult {

    /** Kingdom loss % with the Phase 1 policies. */
    private final double baselineLoss;
    /** Kingdom loss % with all three Phase 2 policies. */
    private final double improvedLoss;

    /**
     * @param baselineLoss loss % with Phase 1 policies
     * @param improvedLoss loss % with Phase 2 policies
     */
    public CampaignResult(double baselineLoss, double improvedLoss) {
        this.baselineLoss = baselineLoss; // store the baseline
        this.improvedLoss = improvedLoss; // store the improved value
    }

    /** @return baseline loss % */
    public double getBaselineLoss() {
        return baselineLoss; // value
    }

    /** @return Phase 2 loss % */
    public double getImprovedLoss() {
        return improvedLoss; // value
    }

    /** @return improvement % (positive = fewer losses) */
    public double getImprovement() {
        return FactorAnalysis.improvement(baselineLoss, improvedLoss); // relative reduction
    }
}
