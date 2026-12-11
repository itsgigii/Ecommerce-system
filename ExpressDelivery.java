import java.util.List;

// Delivery option 2: faster, higher base fee and rate per kg
public class ExpressDelivery implements DeliveryMethod {

    private static final double BASE_FEE = 500;
    private static final double PER_KG = 150;

    @Override
    public double cost(List<CartItem> items) {
        double weight = shippableWeight(items);
        return weight == 0 ? 0 : Money.round(BASE_FEE + PER_KG * weight);
    }

    @Override
    public String getName() {
        return "Express delivery";
    }

    @Override
    public int estimatedDays() {
        return 1;
    }
}
