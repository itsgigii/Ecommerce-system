import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// OOP: composition - a Customer has a ShoppingCart and keeps the orders placed
public class Customer {

    private final String id;
    private final String name;
    private final String email;
    private final String phone;
    private final ShoppingCart cart = new ShoppingCart();
    private final List<Order> orderHistory = new ArrayList<>();

    public Customer(String id, String name, String email, String phone) {
        if (name == null || name.isBlank() || email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A customer needs a name and a valid email");
        }
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public ShoppingCart getCart() {
        return cart;
    }

    public List<Order> getOrderHistory() {
        return Collections.unmodifiableList(orderHistory);
    }

    void recordOrder(Order order) {
        orderHistory.add(order);
    }
}
