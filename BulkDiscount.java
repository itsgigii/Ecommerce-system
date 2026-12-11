// Discount rule 1: 7% off when the cart has 5 or more items
public class BulkDiscount implements DiscountPolicy {

    private static final int MIN_ITEMS = 5;
    private static final double RATE = 0.07;

    @Override
    public double calculate(ShoppingCart cart) {
        if (cart.totalQuantity() < MIN_ITEMS) {
            return 0;
        }
        return Money.round(cart.subtotal() * RATE);
    }

    @Override
    public String label() {
        return "Bulk buy (7% off " + MIN_ITEMS + "+ items)";
    }
}
