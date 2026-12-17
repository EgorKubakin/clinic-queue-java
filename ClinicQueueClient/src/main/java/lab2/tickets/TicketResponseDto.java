package lab2.tickets;

import java.time.LocalTime;

public record TicketResponseDto(int cardNumber, int office, String name, int priority, LocalTime time, String comment, boolean confirmed,String address,TicketType type) {
}
