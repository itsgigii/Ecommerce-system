// Requirement 5: discounts. Interface so new rules can be added without touching OrderService.
public interface DiscountPolicy {

    double calculate(ShoppingCart cart);

    String label();
}
