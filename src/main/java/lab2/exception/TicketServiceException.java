package lab2.exception;

public class TicketServiceException extends RuntimeException {
    public enum ServiceCode{
        INCORRECT_FIELD,
        DUPLICATE_CARD_NUMBER,
        NOT_FOUND,
        NOT_EDITABLE,
        INVALID_ARGUMENT
    }
    private ServiceCode code;
    public TicketServiceException(String message,ServiceCode code) {
        super(message);
        this.code=code;
    }

    public ServiceCode getCode() {
        return code;
    }
}
