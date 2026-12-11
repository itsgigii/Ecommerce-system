import java.util.List;

// Delivery option 1: cheaper, slower, charged by weight
public class StandardDelivery implements DeliveryMethod {

    private static final double BASE_FEE = 250;
    private static final double PER_KG = 60;

    @Override
    public double cost(List<CartItem> items) {
        double weight = shippableWeight(items);
        return weight == 0 ? 0 : Money.round(BASE_FEE + PER_KG * weight);
    }

    @Override
    public String getName() {
        return "Standard delivery";
    }

    @Override
    public int estimatedDays() {
        return 4;
    }
}

