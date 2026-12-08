package subwise.model;

/**
 * Abstract parent class for all subscriptions.
 */
public abstract class Subscription {

    private String name;
    private String category;
    private double baseCost; // cost in RM per billing cycle

    public Subscription(String name, String category, double baseCost) {
        this.name = name;
        this.category = category;
        this.baseCost = baseCost;
    }

    /**
     * Cost normalised to a monthly amount.
     * Each subclass must provide its own calculation (polymorphism).
     */
    public abstract double getMonthlyCost();

    /**
     * Short description of the billing type, e.g. "Monthly" or "Yearly".
     */
    public abstract String getBillingType();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getBaseCost() {
        return baseCost;
    }

    public void setBaseCost(double baseCost) {
        this.baseCost = baseCost;
    }

    @Override
    public String toString() {
        return getBillingType() + " subscription: " + name
                + " (" + category + "), RM" + String.format("%.2f", getMonthlyCost()) + "/month";
    }
}
