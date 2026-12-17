package lab2.spring;

import lab2.heap.BinHeap;
import lab2.tickets.Ticket;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class TicketStore {
    private BinHeap<Ticket> heap;
    private Comparator<Ticket> comparator= (ticket1, ticket2) -> {
        int res = Integer.compare(ticket1.getPriority(), ticket2.getPriority());
        if (res == 0) {
            res = ticket1.getTime().compareTo(ticket2.getTime());
        }
        return res;
    };
    public TicketStore() {
        heap=new BinHeap<>(comparator);
    }

    public Comparator<Ticket> getComparator() {
        return comparator;
    }

    public void setHeap(BinHeap<Ticket> heap) {
        this.heap = heap;
    }

    public BinHeap<Ticket> getHeap() {
        return heap;
    }
    public void clearHeap(){
        this.heap=createHeap();
    }
    public BinHeap<Ticket> createHeap(){
        return new BinHeap<>(comparator);
    }
}
