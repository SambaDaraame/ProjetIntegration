package com.banque.comptes;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/comptes")
public class CompteController {

    public record Solde(String numeroCompte, BigDecimal solde, String instance) {}
    public record Transfert(String compteSource, String compteDestination, BigDecimal montant) {}

    private final JdbcTemplate jdbc;
    private final String instance;

    public CompteController(JdbcTemplate jdbc, @Value("${INSTANCE_NAME:local}") String instance) {
        this.jdbc = jdbc;
        this.instance = instance;
    }

    @GetMapping("/{numero}/solde")
    public Solde solde(@PathVariable("numero") String numero) {
        var r = jdbc.queryForList("select solde from compte where numero = ?", BigDecimal.class, numero);
        if (r.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte inconnu");
        return new Solde(numero, r.get(0), instance);
    }

    /** Débit et crédit dans une même transaction ; le débit conditionnel empêche le découvert. */
    @PostMapping("/transferts")
    @Transactional
    public Solde transferer(@RequestBody Transfert t) {
        if (t.montant() == null || t.montant().signum() <= 0 || t.montant().stripTrailingZeros().scale() > 2
                || t.compteSource() == null || t.compteSource().equals(t.compteDestination())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Demande invalide");
        }
        if (jdbc.update("update compte set solde = solde - ? where numero = ? and solde >= ?",
                t.montant(), t.compteSource(), t.montant()) == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant ou compte inconnu");
        }
        if (jdbc.update("update compte set solde = solde + ? where numero = ?",
                t.montant(), t.compteDestination()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte destination inconnu");
        }
        return solde(t.compteSource());
    }
}
