import java.util.List;
import java.util.function.Function;

// Persistence contract for orders
public interface OrderRepository {

    // Saves the order, its items and the stock reduction as ONE transaction
    void saveCheckout(Order order);

    void updateStatus(String orderId, Order.Status status);

    // Rebuilds saved orders; the lookups turn a stored customer id / product id back into objects
    List<Order> findAll(Function<String, Customer> customerLookup, Function<String, Product> productLookup);

    // Highest order number stored so far (0 if there are no orders), used to continue ORD-xxxx numbering
    int lastOrderNumber();
}
