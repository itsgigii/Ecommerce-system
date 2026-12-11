import java.util.UUID;

// Payment method 1: M-Pesa (checks the phone number and the transaction limit)
public class MpesaPayment implements PaymentMethod {

    private static final double TRANSACTION_LIMIT = 250_000;

    private final String phone;

    public MpesaPayment(String phone) {
        this.phone = phone == null ? "" : phone.replaceAll("[\\s+]", "");
    }

    @Override
    public String pay(double amount, Customer customer) {
        if (!phone.matches("^(254|0)[17]\\d{8}$")) {
            throw new OrderException("Invalid M-Pesa number: " + phone);
        }
        if (amount > TRANSACTION_LIMIT) {
            throw new OrderException("Amount exceeds the M-Pesa limit of " + Money.format(TRANSACTION_LIMIT));
        }
        return "MP" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Override
    public String getName() {
        return "M-Pesa";
    }
}
