package lab2.spring;
import lab2.exception.SerialException;
import lab2.exception.TicketServiceException;
import lab2.heap.BinHeap;
import lab2.io.serializable.Serializer;
import lab2.io.serializable.TicketValidator;
import lab2.io.serializable.binary.BinSerializable;
import lab2.io.serializable.json.JsonSerializer;
import lab2.tickets.Editable;
import lab2.tickets.HomeTicket;
import lab2.tickets.Ticket;
import lab2.tickets.TicketType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class TicketService {
    private final TicketStore store;
    private final List<onStoreChanged> listeners=new ArrayList<>();
    @Autowired
    public TicketService(TicketStore store) {
        this.store = store;
    }

    public synchronized void add(Ticket ticket){
        validate(ticket);
        for (int i = 0;i<store.getHeap().getSize();i++) {
            Ticket ticket1 = store.getHeap().get(i);
            if (ticket.getCardNumber() == ticket1.getCardNumber()) {
                throw new TicketServiceException("field Card Number is already been in tickets", TicketServiceException.ServiceCode.DUPLICATE_CARD_NUMBER);
            }
        }
        store.getHeap().add(ticket);
        notifyListeners();
    }
    public synchronized List<Ticket> findAll(){
        List<Ticket> tickets=new ArrayList<>();
        for(int i = 0;i<store.getHeap().getSize();i++){
            tickets.add(store.getHeap().get(i));
        }
        return tickets;
    }
    public synchronized Ticket findById(int cardNumber) {
        BinHeap<Ticket> heap = store.getHeap();
        int index = heap.search(ticket -> ticket.getCardNumber() == cardNumber);
        if (index == -1) {
            throw new TicketServiceException("Ticket not found", TicketServiceException.ServiceCode.NOT_FOUND);
        }
        return heap.get(index);
    }

    public synchronized void delete(int cardNum){
        try {
            Ticket ticket = findById(cardNum);
            store.getHeap().remove(ticket);
            notifyListeners();
        }catch (NoSuchElementException e){
            throw new TicketServiceException("Element don't find", TicketServiceException.ServiceCode.NOT_FOUND);
        }

    }
    public synchronized Ticket[] mostUrgent(int num){
        if (num <= 0 || num > store.getHeap().getSize()) {
            throw new TicketServiceException("Incorrect value", TicketServiceException.ServiceCode.INVALID_ARGUMENT);
        }
        Ticket[] tickets = new Ticket[num];
        BinHeap<Ticket> copy = store.getHeap().copy();
        copy.clearTrace();
        for (int i = 0; i < num; i++) {
            tickets[i] = copy.pop();
        }
        return tickets;
    }
    public synchronized void changePriority(int cardNum,int priority){

        if(priority<0||priority>3){
            throw new TicketServiceException("Incorrect priority", TicketServiceException.ServiceCode.INVALID_ARGUMENT);
        }
        Ticket ticket = findById(cardNum);
        if(!(ticket instanceof  Editable)){
            throw new TicketServiceException("ticket isn't implements editable",TicketServiceException.ServiceCode.NOT_EDITABLE);
        }
        int index = store.getHeap().search(ticket);
        String address = ticket instanceof HomeTicket home ? home.getAdres() : null;
        Ticket newTicket = TicketType.fromTicket(ticket).createTicket(ticket.getCardNumber(), ticket.getOffice(), ticket.getName(), priority, ticket.getTime(), address, ticket.getComment(), ticket.isConfirmed());
        store.getHeap().replace(index, newTicket);
        notifyListeners();
    }
    public synchronized void merge(Ticket[] tickets){
        if(tickets==null){
            throw new TicketServiceException("Array is null", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }
        BinHeap<Ticket> other = store.createHeap();
        for (Ticket value : tickets) {
            validate(value);
            other.add(value);
        }
        merged(other);

    }
    private void merged(BinHeap<Ticket> other){
        HashSet<Integer> numbers = new HashSet<>();
        for(int i = 0;i<store.getHeap().getSize();i++){
            Ticket ticket = store.getHeap().get(i);
            if(numbers.contains(ticket.getCardNumber())){
                throw new TicketServiceException("field Card Number is already been in tickets", TicketServiceException.ServiceCode.DUPLICATE_CARD_NUMBER);
            }
            numbers.add(ticket.getCardNumber());
        }
        for(int i = 0;i<other.getSize();i++){
            Ticket ticket = other.get(i);
            if(numbers.contains(ticket.getCardNumber())){
                throw new TicketServiceException("field Card Number is already been in tickets", TicketServiceException.ServiceCode.DUPLICATE_CARD_NUMBER);
            }
            numbers.add(ticket.getCardNumber());
        }

        store.getHeap().clearTrace();
        replaceAll(store.getHeap().merge(other));
    }
    public synchronized void merge(BinHeap<Ticket> other){
        if(other==null){
            throw new TicketServiceException("Array is null", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }
        merged(other);
    }
    public Comparator<Ticket> getComparator(){
        return store.getComparator();
    }
    public synchronized void replaceAll(BinHeap<Ticket> tickets){
        if(tickets==null){
            throw new TicketServiceException("Array is null", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }
        tickets.clearTrace();
        store.setHeap(tickets);
        notifyListeners();
    }
    public synchronized void update(Ticket ticket,int cardNumber){
        if(ticket==null){
            throw new TicketServiceException("ticket is null", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }else if(ticket.getCardNumber()!=cardNumber){
            throw new TicketServiceException("Card Number and Request Ticket card number are different", TicketServiceException.ServiceCode.INVALID_ARGUMENT);
        }
        try{
            Ticket selected =findById(cardNumber);
            if(selected.getCardNumber()==ticket.getCardNumber()){
                if(!(selected instanceof Editable)||!(ticket instanceof  Editable)){
                    throw new TicketServiceException("ticket isn't implements editable",TicketServiceException.ServiceCode.NOT_EDITABLE);

                }
                if (selected.getClass() != ticket.getClass()) {
                    throw new TicketServiceException("Ticket types do not match", TicketServiceException.ServiceCode.INVALID_ARGUMENT);
                }
                validate(ticket);
                int index = store.getHeap().search(selected);
                store.getHeap().replace(index, ticket);
                notifyListeners();
                return;
            }
            throw new TicketServiceException("Card numbers do not match", TicketServiceException.ServiceCode.INVALID_ARGUMENT);
        }catch (NoSuchElementException e){
            throw new TicketServiceException("Element don't find", TicketServiceException.ServiceCode.NOT_FOUND);
        }
    }
    public synchronized Ticket next(){
        try {
            Ticket ticket = store.getHeap().pop();
            notifyListeners();
            return ticket;
        }catch (NoSuchElementException e){
            throw new TicketServiceException("Element don't find", TicketServiceException.ServiceCode.NOT_FOUND);
        }

    }
    public synchronized void validate(Ticket ticket){
        if(ticket==null){
            throw new TicketServiceException("ticket is null", TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }
        try {
            TicketValidator.validate(ticket, -1);
        } catch (SerialException e) {
            throw new TicketServiceException(e.getMessage(), TicketServiceException.ServiceCode.INCORRECT_FIELD);
        }

    }
    public synchronized void clearHeap(){
        store.clearHeap();
    }
    public synchronized BinHeap<Ticket> getHeap(){
        return store.getHeap().copy();
    }
    public BinHeap<Ticket> createHeap(){
        return new BinHeap<>(store.getComparator());
    }

    public void imp(String format, MultipartFile file) throws SerialException {
        if (file == null || file.isEmpty()) {
            throw new SerialException("File is empty", SerialException.SerialErrCode.EMPTY_FIELD);
        }
        Serializer serializer = getSerial(format);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new SerialException("Failed to read uploaded file", SerialException.SerialErrCode.FILE_IO, e);
        }
        BinHeap<Ticket> tickets;
        try {
            tickets = serializer.load(bytes, store.getComparator());
        } catch (SerialException e) {
            if (e.getCode() == SerialException.SerialErrCode.FILE_IO) {
                throw new SerialException("Invalid file content", SerialException.SerialErrCode.INCORRECT_FIELD, e);
            }
            throw e;
        }
        replaceAll(tickets);
    }
    public synchronized byte[] exp(String format,int version) throws SerialException {
        Serializer serializer = getSerial(format);
        return serializer.save(store.getHeap(),version);
    }
    private synchronized Serializer getSerial(String format) throws SerialException {
        return switch (format){
            case "json"->new JsonSerializer();
            case "bin"-> new BinSerializable();
            default -> throw new SerialException("Unexpected value: " + format, SerialException.SerialErrCode.INCORRECT_FIELD);
        };
    }
    public void addListener(onStoreChanged method){
        listeners.add(method);

    }
    public void notifyListeners(){
        for (onStoreChanged listener : listeners) {
            listener.onHeapChanged();
        }
    }

}
