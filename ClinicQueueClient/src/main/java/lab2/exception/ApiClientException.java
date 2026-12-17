package lab2.exception;

public class ApiClientException extends RuntimeException {

    int code;
    String errCode;
    public ApiClientException(String message,int code,String errCode) {
        super(message);
        this.code=code;
        this.errCode=errCode;
    }

    public int getCode() {
        return code;
    }
}
