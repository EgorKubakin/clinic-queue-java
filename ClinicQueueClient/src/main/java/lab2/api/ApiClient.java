package lab2.api;

import lab2.heap.BinHeap;
import lab2.tickets.Ticket;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface ApiClient {
    Ticket[] mostUrgent(int k) throws IOException, InterruptedException;

    void changeP(int priority, int cardNumber) throws IOException, InterruptedException;

    void merge(BinHeap<Ticket> other) throws IOException, InterruptedException;

    Ticket next() throws IOException, InterruptedException;

    void add(Ticket tk) throws IOException, InterruptedException;

    Ticket findById(int cardNumber) throws IOException, InterruptedException;

    void imp(Path file, String format) throws IOException, InterruptedException;

    byte[] export(int version, String format) throws IOException, InterruptedException;

    void update(Ticket ticket) throws IOException, InterruptedException;

    void delete(int cardNumber) throws IOException, InterruptedException;

    List<Ticket> findAll() throws IOException, InterruptedException;
}