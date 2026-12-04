package com.banque.soap;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class BanqueService {

    private final Map<String, BigDecimal> soldes = new HashMap<>();
    private final Map<Long, Client> clients = new HashMap<>();
    private long sequence = 0;

    public record Client(String nom, String prenom, String email) {}

    public BanqueService() {
        creerClient(new Client("Ndiaye", "Moussa", "moussa@example.com"), new BigDecimal("5000.00")); // CPT1
        creerClient(new Client("Fall", "Fatou", "fatou@example.com"), new BigDecimal("1500.00")); // CPT2
    }

    public synchronized long creerClient(Client client, BigDecimal soldeInitial) {
        long id = ++sequence;
        clients.put(id, client);
        soldes.put("CPT" + id, soldeInitial);
        return id;
    }

    public synchronized BigDecimal solde(String compte) {
        BigDecimal s = soldes.get(compte);
        if (s == null) throw new BanqueException("Compte inconnu : " + compte);
        return s;
    }

    public synchronized BigDecimal transferer(String source, String destination, BigDecimal montant) {
        if (source.equals(destination)) throw new BanqueException("Comptes identiques");
        solde(destination); // vérifie l'existence avant tout débit
        BigDecimal reste = debiter(source, montant);
        soldes.merge(destination, montant, BigDecimal::add);
        return reste;
    }

    public synchronized BigDecimal debiter(String compte, BigDecimal montant) {
        BigDecimal reste = solde(compte).subtract(montant);
        if (reste.signum() < 0) throw new BanqueException("Solde insuffisant");
        soldes.put(compte, reste);
        return reste;
    }
}
