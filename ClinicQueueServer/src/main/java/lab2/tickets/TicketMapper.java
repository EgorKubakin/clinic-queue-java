package lab2.tickets;

import lab2.exception.TicketServiceException;

public class TicketMapper {
    public static Ticket requestToTicket(TicketRequestDto dto){
        if (dto == null || dto.type() == null || dto.cardNumber() == null || dto.office() == null || dto.priority() == null || dto.confirmed() == null||dto.priority()<0||dto.priority()>3) {
            throw new TicketServiceException("Required fields are missing", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }
        return dto.type().createTicket(dto.cardNumber(),dto.office(),dto.name(),dto.priority(),dto.time(),dto.address(),dto.comment(),dto.confirmed());
    }
    public static TicketResponseDto ticketToResponse(Ticket ticket){
        TicketType ticketType = TicketType.fromTicket(ticket);
        String address = ticketType==TicketType.HOME?((HomeTicket) ticket).getAdres():null;
        return new TicketResponseDto(ticket.getCardNumber(),ticket.getOffice(),ticket.getName(),ticket.getPriority(),ticket.getTime(),ticket.getComment(),ticket.isConfirmed(),address,ticketType);
    }
}
