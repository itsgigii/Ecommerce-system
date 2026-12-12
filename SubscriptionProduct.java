//No shipping, price depends on the billing cycle (monthly, quarterly, yearly)
public class SubscriptionProduct extends Product {

    public enum BillingCycle {
        MONTHLY(1, 0.00),
        QUARTERLY(3, 0.05),
        YEARLY(12, 0.15);

        private final int months;
        private final double discount;

        BillingCycle(int months, double discount) {
            this.months = months;
            this.discount = discount;
        }
    }

    private final BillingCycle cycle;

    public SubscriptionProduct(String id, String name, double monthlyPrice, BillingCycle cycle) {
        super(id, name, monthlyPrice);
        this.cycle = cycle;
    }

    public BillingCycle getCycle() {
        return cycle;
    }

    // Polymorphism: subscriptions price by billing cycle, not a flat price
    @Override
    public double getPrice() {
        double gross = getBasePrice() * cycle.months;
        return Money.round(gross * (1 - cycle.discount));
    }

    @Override
    public String getCategory() {
        return "Subscription";
    }

    @Override
    public boolean requiresShipping() {
        return false;
    }

    @Override
    public String fulfilmentNote() {
        return "Activated on payment, billed " + cycle.name().toLowerCase();
    }
}
