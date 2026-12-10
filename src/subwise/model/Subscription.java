package subwise.model;

import java.time.LocalDate;

/**
 * Abstract parent class for all subscriptions.
 */
public abstract class Subscription {

    private String name;
    private String category;
    private double baseCost; // cost in RM per billing cycle
    private LocalDate renewalDate; // next renewal date (null = not set)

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

    /**
     * The number of whole days until the next renewal, calculated from
     * today. Negative values mean the stored date is in the past.
     */
    public long getDaysUntilRenewal() {
        if (renewalDate == null) {
            return Long.MIN_VALUE; // no renewal date set
        }
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), renewalDate);
    }

    /**
     * Advances the stored renewal date by one billing cycle using the
     * subclass billing type (polymorphism). Month-end dates are handled
     * safely: e.g. 31/01 + 1 month becomes 28/02 (or 29/02 in a leap year).
     * Yearly additions keep the same day and month and handle 29 Feb
     * correctly in non-leap years (moves to 28 Feb).
     */
    public void advanceRenewal() {
        if (renewalDate == null) {
            return;
        }
        renewalDate = nextRenewalAfter(renewalDate);
    }

    /**
     * Computes the next renewal date after the given date, based on the
     * billing cycle. Subclasses override this to add one month or one year.
     */
    protected abstract LocalDate nextRenewalAfter(LocalDate current);

    /**
     * Adds one month to a date, clamping the day to the end of the target
     * month (month-end safe: 31 Jan -> 28/29 Feb).
     */
    protected LocalDate plusOneMonthClamped(LocalDate date) {
        LocalDate next = date.plusMonths(1);
        // plusMonths already clamps day-of-month (31 Jan -> 28 Feb), so this
        // simply returns the safely adjusted date.
        return next;
    }

    /**
     * Adds one year, moving 29 Feb to 28 Feb in non-leap years (plusYears
     * already handles this clamp).
     */
    protected LocalDate plusOneYearClamped(LocalDate date) {
        return date.plusYears(1);
    }

    /**
     * The stored next renewal date, or null when not set.
     */
    public LocalDate getRenewalDate() {
        return renewalDate;
    }

    /**
     * Sets the next renewal date. Null clears it (old records keep working).
     */
    public void setRenewalDate(LocalDate renewalDate) {
        this.renewalDate = renewalDate;
    }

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
