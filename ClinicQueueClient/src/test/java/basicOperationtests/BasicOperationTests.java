
package basicOperationtests;

import lab2.heap.BinHeap;
import lab2.tickets.CloseTicket;
import lab2.tickets.HomeTicket;
import lab2.tickets.RegularTicket;
import lab2.tickets.Ticket;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

public class BasicOperationTests {
    private Comparator<Ticket> comparator=(ticket1, ticket2) -> {
        int res = Integer.compare(ticket1.getPriority(), ticket2.getPriority());
        if (res == 0) {
            res = ticket1.getTime().compareTo(ticket2.getTime());
        }
        return res;
    };

    @Test
    public void add4ElementInHeap(){
        BinHeap<Ticket> heap = new BinHeap<>(comparator);
        Ticket ticket1 = new RegularTicket(120,12,"Egor",2, LocalTime.of(7,30),"",true);
        Ticket ticket2 = new HomeTicket(130,1,"Ivan",1,LocalTime.of(8,30),"New Orleans 33","",true);
        Ticket ticket3 = new CloseTicket(200,15,"Bob",3, LocalTime.of(12,30),"",true);
        Ticket ticket4 = new RegularTicket(150,9,"Kate",0, LocalTime.of(9,30),"",true);
        heap.add(ticket1);
        heap.add(ticket2);
        heap.add(ticket3);
        heap.add(ticket4);
        assertEquals(4,heap.getSize());
        assertEquals(ticket4,heap.getMin());
    }

    @Test
    public void pop1ElementInHeap(){
        BinHeap<Ticket> heap = new BinHeap<>(comparator);
        Ticket ticket1 = new RegularTicket(120,12,"Egor",2, LocalTime.of(7,30),"",true);
        Ticket ticket2 = new HomeTicket(130,1,"Ivan",1,LocalTime.of(8,30),"New Orleans 33","",true);
        Ticket ticket3 = new CloseTicket(200,15,"Bob",3, LocalTime.of(12,30),"",true);
        Ticket ticket4 = new RegularTicket(150,9,"Kate",0, LocalTime.of(9,30),"",true);
        heap.add(ticket1);
        heap.add(ticket2);
        heap.add(ticket3);
        heap.add(ticket4);
        Ticket ticket = heap.pop();
        assertEquals(3,heap.getSize());
        assertEquals(ticket,ticket4);
    }


}
