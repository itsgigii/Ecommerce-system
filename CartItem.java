public class CartItem {

    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        this.product = product;
        this.quantity = quantity;
    }

    public CartItem(CartItem other) {
        this(other.product, other.quantity);
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int extra) {
        quantity += extra;
    }

    public double lineTotal() {
        return Money.round(product.getPrice() * quantity);
    }
}

