package lab2.tickets;

import java.time.LocalTime;

public record TicketRequestDto(Integer cardNumber, Integer office, String name, Integer priority, LocalTime time,String comment,Boolean confirmed,String address,TicketType type) {
}
