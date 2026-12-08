package subwise.ai;

/**
 * A cheaper alternative plan loaded from the catalogue file.
 * One object represents one line of data/alternative_plans.txt.
 * Only "Monthly" and "Yearly" billing types are accepted.
 */
public class AlternativePlan {

    private String serviceName;   // e.g. "Netflix"
    private String planName;      // e.g. "Basic"
    private String category;      // e.g. "Entertainment"
    private double billingAmount; // cost for one billing cycle
    private String billingType;   // "Monthly" or "Yearly" only
    private String features;      // what the plan includes
    private String limitations;   // what the plan lacks

    public AlternativePlan(String serviceName, String planName, String category,
            double billingAmount, String billingType,
            String features, String limitations) {
        if (!"Monthly".equalsIgnoreCase(billingType)
                && !"Yearly".equalsIgnoreCase(billingType)) {
            throw new IllegalArgumentException(
                    "Billing type must be Monthly or Yearly: " + billingType);
        }
        if (billingAmount < 0
                || Double.isNaN(billingAmount)
                || Double.isInfinite(billingAmount)) {
            throw new IllegalArgumentException(
                    "Billing amount must be a finite non-negative number: " + billingAmount);
        }
        this.serviceName = serviceName;
        this.planName = planName;
        this.category = category;
        this.billingAmount = billingAmount;
        this.billingType = billingType;
        this.features = features;
        this.limitations = limitations;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getPlanName() {
        return planName;
    }

    public String getCategory() {
        return category;
    }

    public double getBillingAmount() {
        return billingAmount;
    }

    public String getBillingType() {
        return billingType;
    }

    public String getFeatures() {
        return features;
    }

    public String getLimitations() {
        return limitations;
    }

    /**
     * Monthly-equivalent cost so that monthly and yearly plans can be
     * compared fairly. Yearly plans are divided by 12; monthly plans
     * are used as they are.
     */
    public double getMonthlyCost() {
        if ("Yearly".equalsIgnoreCase(billingType)) {
            return billingAmount / 12.0;
        }
        return billingAmount;
    }

    /**
     * Builds a short readable summary of this plan for a recommendation.
     */
    public String toSummaryText() {
        return serviceName + " " + planName + " (RM"
                + String.format("%.2f", getMonthlyCost())
                + "/month) - Features: " + features
                + ". Limitations: " + limitations;
    }
}
