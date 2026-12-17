package lab2.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionController {
    @ExceptionHandler(TicketServiceException.class)
    public ProblemDetail handlerService(TicketServiceException e){
        HttpStatus status= switch (e.getCode()){
            case INCORRECT_FIELD,INVALID_ARGUMENT -> HttpStatus.valueOf(400);
            case NOT_FOUND -> HttpStatus.valueOf(404);
            case NOT_EDITABLE -> HttpStatus.valueOf(422);
            case DUPLICATE_CARD_NUMBER -> HttpStatus.valueOf(409);

        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,e.getMessage());
        problem.setProperty("code",e.getCode());
        return problem;
    }
    @ExceptionHandler(SerialException.class)
    public ProblemDetail handlerSerial(SerialException e){
        HttpStatus status= switch (e.getCode()){
            case INCORRECT_FIELD,EMPTY_FIELD,EMPTY_TICKET,CAST_CLASS,UNKNOW_CLASS -> HttpStatus.valueOf(400);
            case UNSUPPORTED_VERSION -> HttpStatus.valueOf(422);
            case FILE_IO -> HttpStatus.valueOf(500);
            case DUPLICATE_CARD_NUMBER -> HttpStatus.valueOf(409);
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,e.getMessage());
        problem.setProperty("code",e.getCode());
        return problem;
    }

}
