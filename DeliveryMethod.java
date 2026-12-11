import java.util.List;

// Requirement 7: supporting different delivery methods
public interface DeliveryMethod {

    double cost(List<CartItem> items);

    String getName();

    int estimatedDays();

    // Only physical items add weight, so digital items never raise the delivery cost
    default double shippableWeight(List<CartItem> items) {
        double weight = 0;
        for (CartItem item : items) {
            if (item.getProduct().requiresShipping()) {
                weight += item.getProduct().getWeightKg() * item.getQuantity();
            }
        }
        return weight;
    }
}

