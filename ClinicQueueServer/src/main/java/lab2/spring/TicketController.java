package lab2.spring;
import lab2.tickets.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<TicketResponseDto>> getTickets(
            @RequestParam(value = "priority",required = false) Integer priority,
            @RequestParam(value = "office",required = false) Integer office,
            @RequestParam(value = "type",required = false)TicketType type,
            @RequestParam(value = "name",required = false) String name,
            @RequestParam(value = "confirmed",required = false) Boolean confirmed,
            @RequestParam(value = "comment",required = false)String comment,
            @RequestParam(value = "cardNumber",required = false) Integer cardNumber
            ){
        List<TicketResponseDto> tickets = service.findAll().stream()
                .filter((n)->priority==null|| priority == n.getPriority())
                .filter((n)->office==null|| office == n.getOffice())
                .filter((n)->type==null|| type.support(n))
                .filter((n)->name==null||name.equals(n.getName()))
                .filter(n->cardNumber==null||cardNumber==n.getCardNumber())
                .filter(n->confirmed==null||confirmed==n.isConfirmed())
                .filter(n->comment==null||comment.equals(n.getComment()))
                .map(TicketMapper::ticketToResponse)
                .toList();
        return ResponseEntity.ok(tickets);
    }
    @GetMapping("/{cardNumber}")
    public ResponseEntity<TicketResponseDto> getCard(
            @PathVariable("cardNumber") int cardNumber
    ){
        return ResponseEntity.ok(TicketMapper.ticketToResponse(service.findById(cardNumber)));
    }
    @GetMapping("/next")
    public ResponseEntity<TicketResponseDto> nextTicket(){
        return ResponseEntity.ok(TicketMapper.ticketToResponse(service.nextTicket()));
    }
    @PostMapping("/merge")
    public ResponseEntity<Void> merge(@RequestBody TicketRequestDto[] tickets){
        Ticket[] tickets1 = Arrays.stream(tickets).map(TicketMapper::requestToTicket).toArray(Ticket[]::new);
        service.merge(tickets1);
        return ResponseEntity.noContent().build();
    }
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> putTicket(@RequestBody TicketRequestDto dto){
        Ticket ticket = TicketMapper.requestToTicket(dto);
        service.add(ticket);
        URI location = URI.create("/api/tickets/"+ticket.getCardNumber());
        return ResponseEntity.created(location).build();
    }
    @PutMapping(path = "/{cardNumber}",consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> updateTicket(
            @PathVariable("cardNumber") int cardNumber,
            @RequestBody TicketRequestDto dto
    ){
        Ticket ticket = TicketMapper.requestToTicket(dto);
        service.update(ticket,cardNumber);
        return ResponseEntity.noContent().build();
    }
    @DeleteMapping(path = "/{cardNumber}")
    public ResponseEntity<Void> deleteTicket(
            @PathVariable("cardNumber") int cardNumber
    ){
        service.delete(cardNumber);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/urgent")
    public ResponseEntity<List<TicketResponseDto>> mostUrgent(
            @RequestParam("k") int k
    ){
        Ticket[] tickets =  service.mostUrgent(k);
        List<TicketResponseDto> res = Arrays.stream(tickets).map(TicketMapper::ticketToResponse).toList();
        return ResponseEntity.ok(res);
    }
    @PutMapping("/{cardNumber}/priority")
    public ResponseEntity<Void> changeP(
            @PathVariable("cardNumber") int cardNumber,
            @RequestParam("k") int k
    ){
        service.changePriority(cardNumber,k);
        return ResponseEntity.noContent().build();
    }


}
