import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Design principles: depends only on the interfaces (dependency inversion), so new payment,
// delivery or discount classes need no change here (open/closed). Checkout flow:
// check stock -> apply discount -> add delivery -> pay -> reduce stock -> record order.
public class OrderService {

    private final List<Order> orders = new ArrayList<>();

    // The service only talks to the interfaces, so any payment, delivery or
    // discount implementation can be passed in (polymorphism).
    // discountPolicy may be null when there is no discount.
    public Order checkout(Customer customer, DeliveryMethod delivery,
                          PaymentMethod payment, DiscountPolicy discountPolicy) {
        ShoppingCart cart = customer.getCart();
        if (cart.isEmpty()) {
            throw new OrderException("Cart is empty");
        }

        for (CartItem item : cart.getItems()) {
            if (!item.getProduct().isAvailable(item.getQuantity())) {
                throw new OrderException("Not enough stock for " + item.getProduct().getName());
            }
        }

        boolean needsShipping = cart.getItems().stream().anyMatch(i -> i.getProduct().requiresShipping());
        if (needsShipping && delivery == null) {
            throw new OrderException("Choose a delivery method for physical items");
        }
        DeliveryMethod effectiveDelivery = needsShipping ? delivery : null;

        List<CartItem> snapshot = cart.snapshot();
        double subtotal = cart.subtotal();
        double discount = discountPolicy == null ? 0 : Math.min(discountPolicy.calculate(cart), subtotal);
        String discountLabel = discountPolicy == null ? "None" : discountPolicy.label();
        double deliveryFee = effectiveDelivery == null ? 0 : effectiveDelivery.cost(snapshot);
        double total = Money.round(subtotal - discount + deliveryFee);

        String reference = payment.pay(total, customer);

        for (CartItem item : snapshot) {
            item.getProduct().reserve(item.getQuantity());
        }

        Order order = new Order(customer, snapshot, subtotal, discount, discountLabel,
                effectiveDelivery, deliveryFee, payment, reference);
        order.markPaid();
        orders.add(order);
        customer.recordOrder(order);
        cart.clear();
        return order;
    }

    public List<Order> getOrders() {
        return Collections.unmodifiableList(orders);
    }
}
