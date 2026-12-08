package subwise.manager;

import subwise.model.Subscription;

/**
 * Manages all subscriptions using a plain array and an integer counter.
 * No Java Collections are used.
 */
public class SubscriptionManager {

    private static final int MAX_SUBSCRIPTIONS = 100;

    private Subscription[] subscriptions;
    private int count; // how many slots are actually used

    public SubscriptionManager() {
        subscriptions = new Subscription[MAX_SUBSCRIPTIONS];
        count = 0;
    }

    /**
     * Adds a subscription. Returns true if added, false if the array is full.
     */
    public boolean addSubscription(Subscription s) {
        if (s == null || count >= MAX_SUBSCRIPTIONS) {
            return false;
        }
        subscriptions[count] = s;
        count++;
        return true;
    }

    /**
     * Removes the subscription at the given index by shifting the rest left.
     * Returns true if removed, false if the index is invalid.
     */
    public boolean removeSubscription(int index) {
        if (index < 0 || index >= count) {
            return false;
        }
        for (int i = index; i < count - 1; i++) {
            subscriptions[i] = subscriptions[i + 1];
        }
        subscriptions[count - 1] = null;
        count--;
        return true;
    }

    /**
     * Returns the subscription at the given index, or null if invalid.
     */
    public Subscription getSubscription(int index) {
        if (index < 0 || index >= count) {
            return null;
        }
        return subscriptions[index];
    }

    public int getCount() {
        return count;
    }

    /**
     * Maximum number of subscriptions the array can hold.
     */
    public int getCapacity() {
        return MAX_SUBSCRIPTIONS;
    }

    /**
     * Total monthly cost of all subscriptions.
     */
    public double getTotalMonthlyCost() {
        double total = 0.0;
        for (int i = 0; i < count; i++) {
            total += subscriptions[i].getMonthlyCost();
        }
        return total;
    }

    /**
     * Agreed integration method: gives the AI module a copy of the used
     * portion of the array so it can call
     * generateRecommendations(Subscription[] subscriptions).
     */
    public Subscription[] getSubscriptionsForAdvisor() {
        Subscription[] result = new Subscription[count];
        for (int i = 0; i < count; i++) {
            result[i] = subscriptions[i];
        }
        return result;
    }
}
