import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Design principles: depends only on the interfaces (dependency inversion), so new payment,
// delivery or discount classes need no change here (open/closed). Checkout flow:
// check stock -> apply discount -> add delivery -> pay -> save order and reduce stock -> record order.
// Works in memory only (no-argument constructor) or backed by a database (pass an OrderRepository).
public class OrderService {

    private final List<Order> orders = new ArrayList<>();
    private final OrderRepository repository; // null = memory only

    public OrderService() {
        this.repository = null;
    }

    // Loads the saved orders and attaches each one to its customer's order history
    public OrderService(OrderRepository repository, CustomerRegistry customers, Catalogue catalogue) {
        this.repository = repository;
        Order.resumeNumbering(repository.lastOrderNumber());
        for (Order order : repository.findAll(
                id -> customers.findById(id).orElseThrow(() -> new IllegalStateException("Unknown customer " + id)),
                catalogue::find)) {
            orders.add(order);
            order.getCustomer().recordOrder(order);
        }
    }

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

        Order order = new Order(customer, snapshot, subtotal, discount, discountLabel,
                effectiveDelivery, deliveryFee, payment, reference);
        order.markPaid();

        // One database transaction: save the order and its items and reduce the stock together.
        // If anything fails nothing is saved, the cart is kept and the stock in memory is untouched.
        if (repository != null) {
            try {
                repository.saveCheckout(order);
            } catch (DataAccessException e) {
                throw new OrderException("Order could not be saved: " + e.getMessage());
            }
        }

        for (CartItem item : snapshot) {
            item.getProduct().reserve(item.getQuantity());
        }
        orders.add(order);
        customer.recordOrder(order);
        cart.clear();
        return order;
    }

    // Moves an order forward (PAID -> SHIPPED -> DELIVERED) and saves the new status
    public void updateStatus(Order order, Order.Status next) {
        order.advanceTo(next);
        if (repository != null) {
            repository.updateStatus(order.getId(), next);
        }
    }

    public List<Order> getOrders() {
        return Collections.unmodifiableList(orders);
    }
}
