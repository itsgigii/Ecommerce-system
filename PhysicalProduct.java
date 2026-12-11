// Physical products being priced per unit, need shipping, and stock is checked and reduced when ordered
public class PhysicalProduct extends Product {

    private final double weightKg;
    private int stock;

    public PhysicalProduct(String id, String name, double price, double weightKg, int stock) {
        super(id, name, price);
        if (weightKg <= 0 || stock < 0) {
            throw new IllegalArgumentException("Weight must be positive and stock cannot be negative");
        }
        this.weightKg = weightKg;
        this.stock = stock;
    }

    public int getStock() {
        return stock;
    }

    @Override
    public double getWeightKg() {
        return weightKg;
    }

    @Override
    public boolean isAvailable(int quantity) {
        return quantity <= stock;
    }

    @Override
    public void reserve(int quantity) {
        if (!isAvailable(quantity)) {
            throw new OrderException("Not enough stock for " + getName() + ": requested "
                    + quantity + ", available " + stock);
        }
        stock -= quantity;
    }

    @Override
    public String getCategory() {
        return "Physical";
    }

    @Override
    public boolean requiresShipping() {
        return true;
    }

    @Override
    public String fulfilmentNote() {
        return "Shipped to you (" + weightKg + " kg)";
    }
}

