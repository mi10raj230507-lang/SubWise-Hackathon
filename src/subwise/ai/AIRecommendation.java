package subwise.ai;

/**
 * One recommendation produced by the AI advisor.
 * The GUI panel can display these three values for each recommendation.
 */
public class AIRecommendation {

    private String title;                   // short headline, e.g. "Switch Netflix to Basic"
    private String description;             // longer explanation for the user
    private double estimatedMonthlySavings; // RM saved per month if the user switches

    public AIRecommendation(String title, String description, double estimatedMonthlySavings) {
        this.title = title;
        this.description = description;
        this.estimatedMonthlySavings = estimatedMonthlySavings;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public double getEstimatedMonthlySavings() {
        return estimatedMonthlySavings;
    }

    @Override
    public String toString() {
        return title + " | RM" + String.format("%.2f", estimatedMonthlySavings)
                + "/month | " + description;
    }
}
