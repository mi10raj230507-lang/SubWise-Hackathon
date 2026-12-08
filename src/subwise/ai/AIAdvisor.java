package subwise.ai;

import subwise.model.Subscription;

/**
 * The AI advisor: looks at the user's subscriptions, finds relatively
 * expensive ones, and suggests a cheaper plan from the SAME SERVICE
 * PROVIDER. For example, Netflix Premium is compared against other
 * Netflix plans. Cross-provider suggestions (e.g. Apple Music instead
 * of Spotify) are deliberately not made in this initial version.
 *
 * This is the class Member 1's GUI will call through
 * generateRecommendations(Subscription[] subscriptions).
 */
public class AIAdvisor {

    private PlanCatalogue catalogue;     // alternative plans from the text file
    private SavingsCalculator calculator; // cost and savings maths

    public AIAdvisor() {
        // Missing file = empty catalogue, handled inside PlanCatalogue.
        catalogue = new PlanCatalogue();
        calculator = new SavingsCalculator();
    }

    /**
     * Agreed integration method.
     * For every relatively expensive subscription it looks for a cheaper
     * plan from the same service provider (case-insensitive name match).
     * Always returns an array, never null; empty when there is nothing to
     * suggest (no subscriptions, empty catalogue, or no savings possible).
     */
    public AIRecommendation[] generateRecommendations(Subscription[] subscriptions) {
        if (subscriptions == null || subscriptions.length == 0 || catalogue.isEmpty()) {
            return new AIRecommendation[0];
        }

        double average = calculator.calculateAverageMonthlyCost(subscriptions);

        // First pass: count expensive subscriptions to size our array.
        int expensiveCount = 0;
        for (int i = 0; i < subscriptions.length; i++) {
            if (calculator.isRelativelyExpensive(subscriptions[i], average)) {
                expensiveCount++;
            }
        }
        if (expensiveCount == 0) {
            return new AIRecommendation[0];
        }

        // Second pass: build one recommendation per expensive subscription.
        AIRecommendation[] recommendations = new AIRecommendation[expensiveCount];
        int index = 0;
        for (int i = 0; i < subscriptions.length; i++) {
            Subscription current = subscriptions[i];
            if (current == null || !calculator.isRelativelyExpensive(current, average)) {
                continue;
            }
            // Priority: cheaper plans from the SAME service provider only.
            AlternativePlan[] sameService =
                    catalogue.findAlternatives(current.getName());
            AlternativePlan cheapest =
                    calculator.findCheapestAlternative(sameService);
            if (cheapest == null) {
                continue; // no alternative plan from the same provider
            }
            double savings = calculator.calculateMonthlySavings(current, cheapest);
            if (savings <= 0) {
                continue; // alternative would not actually save money
            }
            recommendations[index] = buildRecommendation(current, cheapest, savings);
            index++;
        }

        // Some expensive subscriptions may have been skipped (no cheaper
        // same-provider plan), so trim the array down to what was filled.
        return trimArray(recommendations, index);
    }

    /**
     * Builds the title and description text for one recommendation.
     */
    private AIRecommendation buildRecommendation(Subscription current,
            AlternativePlan cheapest, double savings) {
        String title = "Switch " + current.getName() + " to "
                + cheapest.getServiceName() + " " + cheapest.getPlanName();

        String description = "Your " + current.getName() + " subscription ("
                + String.format("%.2f", current.getMonthlyCost())
                + " RM/month, " + current.getBillingType() + " billing) is above "
                + "your average subscription cost. The cheaper "
                + cheapest.getServiceName() + " plan: "
                + cheapest.toSummaryText()
                + " Estimated savings: "
                + String.format("%.2f", savings) + " RM/month ("
                + String.format("%.2f", calculator.calculateYearlySavings(current, cheapest))
                + " RM/year).";

        return new AIRecommendation(title, description, savings);
    }

    /**
     * Copies the first used slots of an array into a right-sized array.
     */
    private AIRecommendation[] trimArray(AIRecommendation[] source, int used) {
        AIRecommendation[] result = new AIRecommendation[used];
        for (int i = 0; i < used; i++) {
            result[i] = source[i];
        }
        return result;
    }
}
