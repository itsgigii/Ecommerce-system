// Unchecked wrapper for SQLException, so the rest of the app (like OrderException) needs no try/catch for SQL
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
