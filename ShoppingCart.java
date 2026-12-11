import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//Demonstrating customer shopping carts
// OOP: composition - a cart is made of CartItems, and each Customer owns a cart
public class ShoppingCart {

    private final List<CartItem> items = new ArrayList<>();

    public void add(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        for (CartItem item : items) {
            if (item.getProduct().getId().equals(product.getId())) {
                item.addQuantity(quantity);
                return;
            }
        }
        items.add(new CartItem(product, quantity));
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<CartItem> snapshot() {
        List<CartItem> copy = new ArrayList<>();
        for (CartItem item : items) {
            copy.add(new CartItem(item));
        }
        return copy;
    }

    public int totalQuantity() {
        int total = 0;
        for (CartItem item : items) {
            total += item.getQuantity();
        }
        return total;
    }

    public double subtotal() {
        double total = 0;
        for (CartItem item : items) {
            total += item.lineTotal();
        }
        return Money.round(total);
    }

    public String display() {
        if (items.isEmpty()) {
            return "Cart is empty.";
        }
        StringBuilder sb = new StringBuilder();
        for (CartItem item : items) {
            sb.append(String.format("  %-28s x%-3d %14s%n",
                    item.getProduct().getName(), item.getQuantity(), Money.format(item.lineTotal())));
        }
        sb.append(String.format("  %-33s %14s", "Subtotal", Money.format(subtotal())));
        return sb.toString();
    }
}
