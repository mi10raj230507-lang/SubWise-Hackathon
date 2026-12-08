package subwise.model;

/**
 * A subscription that is billed every month.
 */
public class MonthlySubscription extends Subscription {

    public MonthlySubscription(String name, String category, double monthlyCost) {
        super(name, category, monthlyCost);
    }

    @Override
    public double getMonthlyCost() {
        return getBaseCost();
    }

    @Override
    public String getBillingType() {
        return "Monthly";
    }
}
