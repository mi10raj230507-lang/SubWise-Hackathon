package subwise.model;

/**
 * A subscription that is billed once per year.
 * The yearly price is often cheaper than paying monthly for 12 months.
 */
public class YearlySubscription extends Subscription {

    public YearlySubscription(String name, String category, double yearlyCost) {
        super(name, category, yearlyCost);
    }

    @Override
    public double getMonthlyCost() {
        return getBaseCost() / 12.0;
    }

    @Override
    public String getBillingType() {
        return "Yearly";
    }
}
