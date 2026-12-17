package lab2.tickets;

import java.time.LocalTime;

public enum TicketType {

    REGULAR {
        @Override
        public Ticket createTicket(int cardNumber, int office, String name, int priority, LocalTime time, String address, String comment, boolean confirmed) {
            return new RegularTicket(cardNumber, office, name, priority, time, comment, confirmed);
        }

        @Override
        public boolean support(Ticket ticket) {
            return ticket instanceof RegularTicket;
        }
    },

    HOME {
        @Override
        public Ticket createTicket(int cardNumber, int office, String name, int priority, LocalTime time, String address, String comment, boolean confirmed) {
            return new HomeTicket(cardNumber, office, name, priority, time, address, comment, confirmed);
        }

        @Override
        public boolean support(Ticket ticket) {
            return ticket instanceof HomeTicket;
        }
    },

    CLOSED {
        @Override
        public Ticket createTicket(int cardNumber, int office, String name, int priority, LocalTime time, String address, String comment, boolean confirmed) {
            return new CloseTicket(cardNumber, office, name, priority, time, comment, confirmed);
        }

        @Override
        public boolean support(Ticket ticket) {
            return ticket instanceof CloseTicket;
        }
    };

    public abstract Ticket createTicket(int cardNumber, int office, String name, int priority, LocalTime time, String address, String comment, boolean confirmed);

    public abstract boolean support(Ticket ticket);

    public static TicketType fromTicket(Ticket ticket) {
        for (TicketType type : values()) {
            if (type.support(ticket)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported ticket type");
    }
}