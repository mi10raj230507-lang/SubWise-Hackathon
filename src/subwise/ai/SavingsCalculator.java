package subwise.ai;

import subwise.model.Subscription;

/**
 * Calculates monthly-equivalent costs, the average subscription cost,
 * and potential savings between a subscription and an alternative plan.
 * All arithmetic works on monthly-normalised values so that monthly and
 * yearly subscriptions can be compared fairly.
 */
public class SavingsCalculator {

    /**
     * Average monthly cost across all given subscriptions.
     * Null entries inside the array are skipped safely.
     * Returns 0.0 if the array is empty, null, or holds no valid entries.
     */
    public double calculateAverageMonthlyCost(Subscription[] subscriptions) {
        if (subscriptions == null || subscriptions.length == 0) {
            return 0.0;
        }
        double total = 0.0;
        int validCount = 0;
        for (int i = 0; i < subscriptions.length; i++) {
            if (subscriptions[i] != null) {
                total += subscriptions[i].getMonthlyCost();
                validCount++;
            }
        }
        if (validCount == 0) {
            return 0.0;
        }
        return total / validCount;
    }

    /**
     * Total monthly spending across all subscriptions.
     * Null entries inside the array are skipped safely.
     */
    public double calculateTotalMonthlySpending(Subscription[] subscriptions) {
        if (subscriptions == null) {
            return 0.0;
        }
        double total = 0.0;
        for (int i = 0; i < subscriptions.length; i++) {
            if (subscriptions[i] != null) {
                total += subscriptions[i].getMonthlyCost();
            }
        }
        return total;
    }

    /**
     * A subscription is relatively expensive when its monthly cost is
     * strictly greater than the average monthly cost (no extra multiplier).
     */
    public boolean isRelativelyExpensive(Subscription s, double averageMonthlyCost) {
        if (s == null) {
            return false;
        }
        return s.getMonthlyCost() > averageMonthlyCost;
    }

    /**
     * Finds the cheapest alternative plan (by monthly-equivalent cost)
     * among the given candidate plans. Null entries are skipped safely.
     * Returns null if there are no valid candidates.
     */
    public AlternativePlan findCheapestAlternative(AlternativePlan[] candidates) {
        if (candidates == null || candidates.length == 0) {
            return null;
        }
        AlternativePlan cheapest = null;
        for (int i = 0; i < candidates.length; i++) {
            if (candidates[i] == null) {
                continue; // skip null entries safely
            }
            if (cheapest == null
                    || candidates[i].getMonthlyCost() < cheapest.getMonthlyCost()) {
                cheapest = candidates[i];
            }
        }
        return cheapest; // null when every entry was null
    }

    /**
     * Monthly savings if the user switched from their subscription
     * to the given alternative plan. Never negative: if the alternative
     * is actually more expensive, savings are 0.
     */
    public double calculateMonthlySavings(Subscription s, AlternativePlan alternative) {
        if (s == null || alternative == null) {
            return 0.0;
        }
        double savings = s.getMonthlyCost() - alternative.getMonthlyCost();
        if (savings < 0) {
            return 0.0;
        }
        return savings;
    }

    /**
     * Yearly savings: twelve times the monthly savings.
     */
    public double calculateYearlySavings(Subscription s, AlternativePlan alternative) {
        return calculateMonthlySavings(s, alternative) * 12.0;
    }
}
