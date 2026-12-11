// OOP: abstract base class. Each product category extends it and overrides
// pricing, delivery and processing behaviour (inheritance + polymorphism).
public abstract class Product {

    private final String id;
    private final String name;
    private final double basePrice;

    protected Product(String id, String name, double basePrice) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product needs an id and a name");
        }
        if (basePrice < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    protected double getBasePrice() {
        return basePrice;
    }

    public double getPrice() {
        return basePrice;
    }

    public double getWeightKg() {
        return 0;
    }

    public boolean isAvailable(int quantity) {
        return true;
    }

    public void reserve(int quantity) {
    }

    public abstract String getCategory();

    public abstract boolean requiresShipping();

    public abstract String fulfilmentNote();

    // Requirement 3: displaying product details and prices
    public String describe() {
        return String.format("%-7s %-26s %14s  %-12s", id, name, Money.format(getPrice()), getCategory());
    }
}
