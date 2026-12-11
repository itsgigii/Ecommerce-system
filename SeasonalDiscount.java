// Discount rule 2: a percentage off for a named campaign
public class SeasonalDiscount implements DiscountPolicy {

    private final String campaign;
    private final double rate;

    public SeasonalDiscount(String campaign, double rate) {
        if (rate <= 0 || rate >= 1) {
            throw new IllegalArgumentException("Rate must be between 0 and 1");
        }
        this.campaign = campaign;
        this.rate = rate;
    }

    @Override
    public double calculate(ShoppingCart cart) {
        return Money.round(cart.subtotal() * rate);
    }

    @Override
    public String label() {
        return campaign + " (" + Math.round(rate * 100) + "% off)";
    }
}
