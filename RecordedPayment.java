// A payment that already happened, rebuilt from the database so loaded orders can still print receipts.
// It can describe the payment but never charge anyone again.
public class RecordedPayment implements PaymentMethod {

    private final String name;

    public RecordedPayment(String name) {
        this.name = name;
    }

    @Override
    public String pay(double amount, Customer customer) {
        throw new OrderException("This is a recorded " + name + " payment and cannot be charged again");
    }

    @Override
    public String getName() {
        return name;
    }
}
