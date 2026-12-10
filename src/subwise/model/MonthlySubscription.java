package subwise.model;

import java.time.LocalDate;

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

    /**
     * Next monthly renewal: one calendar month later (month-end clamped
     * automatically by LocalDate.plusMonths, e.g. 31 Jan -> 28 Feb).
     */
    @Override
    protected LocalDate nextRenewalAfter(LocalDate current) {
        return plusOneMonthClamped(current);
    }
}
