import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// OOP: composition - an Order is built from a customer, items, a delivery method and a payment method
public class Order {

    public enum Status { PENDING, PAID, SHIPPED, DELIVERED }

    private static final AtomicInteger COUNTER = new AtomicInteger(1000);

    private final String id;
    private final Customer customer;
    private final List<CartItem> items;
    private final double subtotal;
    private final double discount;
    private final String discountLabel;
    private final DeliveryMethod delivery;
    private final double deliveryFee;
    private final PaymentMethod paymentMethod;
    private final String paymentRef;
    private final LocalDateTime placedAt;
    private Status status;

    // Normal constructor: a brand new order gets the next order number and the current time
    public Order(Customer customer, List<CartItem> items, double subtotal, double discount,
                 String discountLabel, DeliveryMethod delivery, double deliveryFee,
                 PaymentMethod paymentMethod, String paymentRef) {
        this("ORD-" + COUNTER.incrementAndGet(), customer, items, subtotal, discount, discountLabel,
                delivery, deliveryFee, paymentMethod, paymentRef, LocalDateTime.now(), Status.PENDING);
    }

    // Persistence constructor: rebuilds an order that was saved earlier (id, time and status come from the database)
    public Order(String id, Customer customer, List<CartItem> items, double subtotal, double discount,
                 String discountLabel, DeliveryMethod delivery, double deliveryFee,
                 PaymentMethod paymentMethod, String paymentRef, LocalDateTime placedAt, Status status) {
        this.id = id;
        this.customer = customer;
        this.items = items;
        this.subtotal = subtotal;
        this.discount = discount;
        this.discountLabel = discountLabel;
        this.delivery = delivery;
        this.deliveryFee = deliveryFee;
        this.paymentMethod = paymentMethod;
        this.paymentRef = paymentRef;
        this.placedAt = placedAt;
        this.status = status;
    }

    // After loading saved orders, new order numbers must continue after the highest one already stored
    public static void resumeNumbering(int lastUsedNumber) {
        COUNTER.accumulateAndGet(lastUsedNumber, Math::max);
    }

    //Customer order total after discount and delivery
    public double total() {
        return Money.round(Math.max(0, subtotal - discount) + deliveryFee);
    }

    public void markPaid() {
        status = Status.PAID;
    }

    public void advanceTo(Status next) {
        if (next.ordinal() < status.ordinal()) {
            throw new IllegalStateException("Cannot move order from " + status + " to " + next);
        }
        status = next;
    }

    public String getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getDiscount() {
        return discount;
    }

    public String getDiscountLabel() {
        return discountLabel;
    }

    public DeliveryMethod getDelivery() {
        return delivery;
    }

    public double getDeliveryFee() {
        return deliveryFee;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public LocalDateTime getPlacedAt() {
        return placedAt;
    }

    public Status getStatus() {
        return status;
    }
}
