package subwise.ai;

import subwise.model.Subscription;

/**
 * The AI advisor: a simple rule-based savings advisor.
 *
 * It analyses ALL subscriptions (prioritising relatively expensive ones),
 * suggests a cheaper plan from the SAME SERVICE PROVIDER, detects possible
 * overlapping categories, and generates personalised saving tips.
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
     * Analyses ALL subscriptions: relatively expensive ones are prioritised
     * first, then the remaining ones. For every subscription with a cheaper
     * plan from the same service provider (case-insensitive name match) a
     * recommendation is produced. Zero or negative savings are never
     * recommended. Always returns an array, never null.
     */
    public AIRecommendation[] generateRecommendations(Subscription[] subscriptions) {
        if (subscriptions == null || subscriptions.length == 0 || catalogue.isEmpty()) {
            return new AIRecommendation[0];
        }

        double average = calculator.calculateAverageMonthlyCost(subscriptions);

        // Result array can hold at most one recommendation per subscription.
        AIRecommendation[] recommendations = new AIRecommendation[subscriptions.length];
        int index = 0;

        // Pass 1: relatively expensive subscriptions first (highest priority).
        for (int i = 0; i < subscriptions.length; i++) {
            Subscription current = subscriptions[i];
            if (current == null || !calculator.isRelativelyExpensive(current, average)) {
                continue;
            }
            AIRecommendation rec = buildRecommendationIfCheaper(current);
            if (rec != null) {
                recommendations[index] = rec;
                index++;
            }
        }

        // Pass 2: all remaining subscriptions (still analysed, lower priority).
        for (int i = 0; i < subscriptions.length; i++) {
            Subscription current = subscriptions[i];
            if (current == null || calculator.isRelativelyExpensive(current, average)) {
                continue; // already handled in pass 1
            }
            AIRecommendation rec = buildRecommendationIfCheaper(current);
            if (rec != null) {
                recommendations[index] = rec;
                index++;
            }
        }

        return trimArray(recommendations, index);
    }

    /**
     * Looks for a cheaper same-provider plan for one subscription and builds
     * the recommendation. Returns null when there is no cheaper alternative
     * (no provider match, or savings of zero or less).
     */
    private AIRecommendation buildRecommendationIfCheaper(Subscription current) {
        AlternativePlan[] sameService = catalogue.findAlternatives(current.getName());
        AlternativePlan cheapest = calculator.findCheapestAlternative(sameService);
        if (cheapest == null) {
            return null; // no alternative plan from the same provider
        }
        double savings = calculator.calculateMonthlySavings(current, cheapest);
        if (savings <= 0) {
            return null; // alternative would not actually save money
        }
        return buildRecommendation(current, cheapest, savings);
    }

    /**
     * Builds the title and description text for one recommendation.
     */
    private AIRecommendation buildRecommendation(Subscription current,
            AlternativePlan cheapest, double savings) {
        String title = "Switch " + current.getName() + " to "
                + cheapest.getServiceName() + " " + cheapest.getPlanName();

        String description = "Your " + current.getName() + " subscription costs "
                + String.format("%.2f", current.getMonthlyCost())
                + " RM/month (" + current.getBillingType() + " billing). The cheaper "
                + cheapest.getServiceName() + " plan: "
                + cheapest.toSummaryText();

        return new AIRecommendation(title, description, savings);
    }

    /**
     * Detects possible overlapping subscriptions: two or more subscriptions
     * that share the same category (case-insensitive). These are described
     * as POSSIBLE overlaps only - the user decides what to do.
     * Returns a right-sized String[], never null.
     */
    public String[] findOverlappingCategories(Subscription[] subscriptions) {
        if (subscriptions == null || subscriptions.length < 2) {
            return new String[0];
        }

        String[] overlaps = new String[subscriptions.length];
        int overlapCount = 0;

        for (int i = 0; i < subscriptions.length; i++) {
            if (subscriptions[i] == null) {
                continue;
            }
            // Only report each category once (the first occurrence).
            boolean alreadyReported = false;
            for (int r = 0; r < overlapCount; r++) {
                String reportedCategory = extractCategory(overlaps[r]);
                if (reportedCategory != null
                        && reportedCategory.equalsIgnoreCase(subscriptions[i].getCategory())) {
                    alreadyReported = true;
                    break;
                }
            }
            if (alreadyReported) {
                continue;
            }
            // Collect the member names of this category.
            String[] members = new String[subscriptions.length];
            int memberCount = 0;
            for (int j = 0; j < subscriptions.length; j++) {
                if (subscriptions[j] != null
                        && subscriptions[j].getCategory() != null
                        && subscriptions[j].getCategory()
                                .equalsIgnoreCase(subscriptions[i].getCategory())) {
                    members[memberCount] = subscriptions[j].getName();
                    memberCount++;
                }
            }
            if (memberCount >= 2) {
                overlaps[overlapCount] = "Possible overlap in category '"
                        + subscriptions[i].getCategory() + "': "
                        + joinNames(members, memberCount)
                        + ". Review whether you need all of them (not a confirmed duplicate).";
                overlapCount++;
            }
        }
        return trimStrings(overlaps, overlapCount);
    }

    /**
     * Extracts the category name from an overlap message produced above,
     * so already-reported categories are not repeated.
     */
    private String extractCategory(String overlapMessage) {
        int start = overlapMessage.indexOf('\'');
        int end = overlapMessage.lastIndexOf('\'');
        if (start >= 0 && end > start) {
            return overlapMessage.substring(start + 1, end);
        }
        return null;
    }

    /**
     * Joins subscription names into a readable list: "A, B and C".
     */
    private String joinNames(String[] names, int count) {
        String result = "";
        for (int i = 0; i < count; i++) {
            if (i == count - 1 && count > 1) {
                result += " and ";
            } else if (i > 0) {
                result += ", ";
            }
            result += names[i];
        }
        return result;
    }

    /**
     * Generates personalised saving tips based on the user's subscriptions,
     * the recommendations produced, and their overall spending.
     * Simple rule-based logic using plain arrays only.
     * Returns a right-sized String[], never null.
     */
    public String[] generateTips(Subscription[] subscriptions, AIRecommendation[] recommendations) {
        if (subscriptions == null || subscriptions.length == 0) {
            return new String[0];
        }

        String[] tips = new String[subscriptions.length + recommendations.length + 4];
        int tipCount = 0;

        double totalMonthly = calculator.calculateTotalMonthlySpending(subscriptions);
        double average = calculator.calculateAverageMonthlyCost(subscriptions);

        // Tip 1: overall monthly spending.
        tips[tipCount] = "You currently spend RM"
                + String.format("%.2f", totalMonthly) + " per month (RM"
                + String.format("%.2f", totalMonthly * 12.0) + " per year) on subscriptions.";
        tipCount++;

        // Tip 2: highest monthly subscription cost.
        Subscription highest = null;
        for (int i = 0; i < subscriptions.length; i++) {
            if (subscriptions[i] == null) {
                continue;
            }
            if (highest == null
                    || subscriptions[i].getMonthlyCost() > highest.getMonthlyCost()) {
                highest = subscriptions[i];
            }
        }
        if (highest != null && totalMonthly > 0) {
            double share = highest.getMonthlyCost() / totalMonthly * 100.0;
            tips[tipCount] = "Your biggest cost is " + highest.getName() + " at RM"
                    + String.format("%.2f", highest.getMonthlyCost())
                    + "/month, which is " + String.format("%.0f", share)
                    + "% of your total subscription spending.";
            tipCount++;
        }

        // Tip 3: possible overlapping categories.
        String[] overlaps = findOverlappingCategories(subscriptions);
        for (int i = 0; i < overlaps.length; i++) {
            tips[tipCount] = overlaps[i];
            tipCount++;
        }

        // Tip 4: yearly subscriptions - good habit worth noting.
        int yearlyCount = 0;
        for (int i = 0; i < subscriptions.length; i++) {
            if (subscriptions[i] != null && subscriptions[i].getBaseCost() > 0
                    && "Yearly".equals(subscriptions[i].getBillingType())) {
                yearlyCount++;
            }
        }
        if (yearlyCount > 0) {
            tips[tipCount] = "You have " + yearlyCount
                    + " yearly subscription(s) - paying yearly often works out cheaper than monthly.";
            tipCount++;
        } else {
            tips[tipCount] = "All of your subscriptions are billed monthly - check whether "
                    + "yearly plans exist for them, as they are often cheaper overall.";
            tipCount++;
        }

        // Tip 5: total available savings from the recommendations.
        if (recommendations != null && recommendations.length > 0) {
            double totalMonthlySavings = 0.0;
            for (int i = 0; i < recommendations.length; i++) {
                totalMonthlySavings += recommendations[i].getEstimatedMonthlySavings();
            }
            tips[tipCount] = "If you accepted all " + recommendations.length
                    + " recommendation(s) above, you would save RM"
                    + String.format("%.2f", totalMonthlySavings) + " per month (RM"
                    + String.format("%.2f", totalMonthlySavings * 12.0) + " per year).";
            tipCount++;
        } else {
            tips[tipCount] = "No cheaper same-provider plans were found in the catalogue "
                    + "for your current subscriptions - you are on the cheapest known plans.";
            tipCount++;
        }

        return trimStrings(tips, tipCount);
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

    /**
     * Copies the first used slots of a String array into a right-sized array.
     */
    private String[] trimStrings(String[] source, int used) {
        String[] result = new String[used];
        for (int i = 0; i < used; i++) {
            result[i] = source[i];
        }
        return result;
    }
}
