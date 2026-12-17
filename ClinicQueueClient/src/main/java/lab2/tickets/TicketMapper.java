package lab2.tickets;

public class TicketMapper {

    public static Ticket responseToTicket(TicketResponseDto dto) {
        return dto.type().createTicket(dto.cardNumber(), dto.office(), dto.name(), dto.priority(), dto.time(), dto.address(), dto.comment(), dto.confirmed());
    }

    public static TicketRequestDto ticketToRequest(Ticket ticket) {
        TicketType ticketType = TicketType.fromTicket(ticket);
        String address = ticketType == TicketType.HOME ? ((HomeTicket) ticket).getAdres() : null;
        return new TicketRequestDto(ticket.getCardNumber(), ticket.getOffice(), ticket.getName(), ticket.getPriority(), ticket.getTime(), ticket.getComment(), ticket.isConfirmed(), address, ticketType);
    }
}