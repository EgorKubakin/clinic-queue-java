package lab2.spring;

import lab2.exception.SerialException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Objects;

@RestController
@RequestMapping("/api")
public class FileController {
    private final TicketService service;

    public FileController(TicketService service) {
        this.service = service;
    }

    @PostMapping(path = "/import",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> importTickets(
            @RequestParam("format") String format,
            @RequestPart("file")MultipartFile file
    ) throws SerialException {
        if(!(format.equals("json")||format.equals("bin"))){
            throw new SerialException("Invalid format", SerialException.SerialErrCode.INCORRECT_FIELD);
        }
        service.imp(format,file);
        return ResponseEntity.noContent().build();
    }
    @PostMapping(path="/export")
    public ResponseEntity<byte[]> exportTickets(
            @RequestParam("format") String format,
            @RequestParam( value = "version",defaultValue = "3") int version
    ) throws SerialException {

        if(!(format.equals("json")||format.equals("bin"))||version<1||version>3){
            throw new SerialException("Invalid parameter", SerialException.SerialErrCode.INCORRECT_FIELD);
        }
        byte[] tickets = service.exp(format,version);
        if(format.equals("json")) {
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets.json\"").contentType(MediaType.APPLICATION_JSON).body(tickets);
        }else {
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets.bin\"").contentType(MediaType.APPLICATION_OCTET_STREAM).body(tickets);
        }


    }
}
