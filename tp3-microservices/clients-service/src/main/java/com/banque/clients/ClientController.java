package com.banque.clients;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/clients")
public class ClientController {

    public record Client(Long id, String nom, String prenom, String email) {}

    private final Map<Long, Client> clients = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Client ajouter(@RequestBody Client c) {
        var client = new Client(sequence.incrementAndGet(), c.nom(), c.prenom(), c.email());
        clients.put(client.id(), client);
        return client;
    }

    @GetMapping("/{id}")
    public Client lire(@PathVariable("id") Long id) {
        var client = clients.get(id);
        if (client == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client inconnu");
        return client;
    }
}
