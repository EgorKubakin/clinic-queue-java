package lab2.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lab2.exception.ApiClientException;
import lab2.exception.SerialException;
import lab2.heap.BinHeap;
import lab2.io.serializable.Serializer;
import lab2.io.serializable.binary.BinSerializable;
import lab2.io.serializable.json.JsonSerializer;
import lab2.tickets.Ticket;
import lab2.tickets.TicketMapper;
import lab2.tickets.TicketRequestDto;
import lab2.tickets.TicketResponseDto;
import org.springframework.http.ProblemDetail;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HttpApiClient implements ApiClient{
    private final HttpClient client;
    private final  ObjectMapper mapper;
    private final String baseUrl = "http://localhost:8080/api/tickets";

    public HttpApiClient() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }
    private void checkResponse(HttpResponse<?> response, int expectedStatus) {
        int status = response.statusCode();
        if (status == expectedStatus) {
            return;
        }
        String message = "Ошибка HTTP " + status;
        String code = "";
        Object rawBody = response.body();
        String body = rawBody instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : rawBody == null ? "" : rawBody.toString();
        if (!body.isBlank()) {
            try {
                JsonNode error = mapper.readTree(body);
                if (error != null) {
                    String detail = error.path("detail").asText("");
                    if (!detail.isBlank()) {
                        message = detail;
                    }
                    code = error.path("code").asText("");
                }
            } catch (JsonProcessingException ignored) {}
        }
        throw new ApiClientException(message, status, code);
    }
    public Ticket[] mostUrgent(int k) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/urgent?k="+k)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,200);
        List<Ticket> tickets = mapper.readValue(response.body(), new TypeReference<List<TicketResponseDto>>() {}).stream().map(TicketMapper::responseToTicket).toList();
        return tickets.toArray(Ticket[]::new);

    }
    public void changeP(int priority,int cardNumber) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/"+cardNumber+"/priority?k="+priority)).timeout(Duration.ofSeconds(10)).PUT(HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,204);
    }
    public void merge(BinHeap<Ticket> other) throws IOException, InterruptedException {
        TicketRequestDto[] tickets = new TicketRequestDto[other.getSize()];
        for(int i = 0;i<other.getSize();i++){
            tickets[i] = TicketMapper.ticketToRequest(other.get(i));
        }
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/merge")).header("Content-Type", "application/json").timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(tickets))).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,204);
    }
    public Ticket next() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/next")).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,200);
        return TicketMapper.responseToTicket(mapper.readValue(response.body(), TicketResponseDto.class));
    }
    public void add(Ticket tk) throws IOException, InterruptedException {
        TicketRequestDto ticket = TicketMapper.ticketToRequest(tk);
        String format = mapper.writeValueAsString(ticket);
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl)).header("Content-Type", "application/json").timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(format)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,201);

    }
    public Ticket findById(int cardNumber) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/"+cardNumber)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,200);
        return TicketMapper.responseToTicket(mapper.readValue(response.body(), TicketResponseDto.class));
    }
    public void imp(Path file,String format) throws IOException, InterruptedException {
        String nm;
        if(format.equals("bin")){
            nm ="octet-stream";
        }else {
            nm = "json";
        }
        String boundary = UUID.randomUUID().toString();
        String start = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; "
                + "name=\"file\"; filename=\"tickets"+format+"\"\r\n"
                + "Content-Type: application/"+nm+"\r\n"
                + "\r\n";
        String end = "\r\n--" + boundary + "--\r\n";
        HttpRequest.BodyPublisher body =  HttpRequest.BodyPublishers.concat(
                HttpRequest.BodyPublishers.ofString(start),
                HttpRequest.BodyPublishers.ofFile(file),
                HttpRequest.BodyPublishers.ofString(end)
        );
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create("http://localhost:8080/api"+"/import?format="+format))
                .header("Content-Type","multipart/form-data; boundary="+boundary).timeout(Duration.ofSeconds(10)).POST(body).build();
        HttpResponse<String> response = client.send(request,HttpResponse.BodyHandlers.ofString());
        checkResponse(response,204);
    }
    public byte[] export(int version,String format) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create("http://localhost:8080/api"+"/export?format="+format+"&version="+version)).timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        checkResponse(response,200);
        return response.body();
    }
    public void update(Ticket ticket) throws IOException, InterruptedException {
        int cardNumber = ticket.getCardNumber();
        TicketRequestDto ticketRequestDto = TicketMapper.ticketToRequest(ticket);
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/"+cardNumber)).header("Content-Type", "application/json").timeout(Duration.ofSeconds(10)).PUT(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(ticketRequestDto))).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,204);

    }
    public void delete(int cardNumber) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl+"/"+cardNumber)).timeout(Duration.ofSeconds(10)).DELETE().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,204);

    }
    public List<Ticket> findAll() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkResponse(response,200);
        return mapper.readValue(response.body(), new TypeReference<List<TicketResponseDto>>() {}).stream().map(TicketMapper::responseToTicket).toList();
    }



}
