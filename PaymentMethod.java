//Processing payments using different payment methods.
// Returns a payment reference, or throws OrderException if the payment is declined.
public interface PaymentMethod {  // polymorphism: callers never need to know which method is used

    String pay(double amount, Customer customer);

    String getName();
}
