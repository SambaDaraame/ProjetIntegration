package com.banque.virements;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/virements")
public class VirementController {

    public record Solde(String numeroCompte, BigDecimal solde, String instance) {}
    public record Virement(String compteSource, String compteDestination, BigDecimal montant) {}
    public record Resultat(String statut, String message, Solde compte) {}

    private final RestClient comptes;
    private final CircuitBreakerFactory<?, ?> breakers;

    public VirementController(@Qualifier("loadBalancedBuilder") RestClient.Builder builder,
                              CircuitBreakerFactory<?, ?> breakers) {
        this.comptes = builder.baseUrl("http://comptes-service").build();
        this.breakers = breakers;
    }

    /** Appel au solde protégé par le disjoncteur, avec réponse de repli. */
    @GetMapping("/solde/{numero}")
    public Solde solde(@PathVariable("numero") String numero) {
        return breakers.create("solde").run(
                () -> comptes.get().uri("/comptes/{n}/solde", numero).retrieve().body(Solde.class),
                erreur -> {
                    if (erreur instanceof HttpClientErrorException e) throw e; // erreur métier, pas une panne
                    return new Solde(numero, null, "repli");
                });
    }

    @PostMapping
    public ResponseEntity<Resultat> virer(@RequestBody Virement v) {
        Solde actuel = solde(v.compteSource());
        if (actuel.solde() == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new Resultat("REFUSE", "Solde indisponible, réessayez plus tard", actuel));
        }
        // Pas de nouvelle tentative automatique : un virement ne doit pas être rejoué.
        Solde apres = comptes.post().uri("/comptes/transferts").body(v).retrieve().body(Solde.class);
        return ResponseEntity.status(HttpStatus.CREATED).body(new Resultat("OK", "Virement effectué", apres));
    }

    @ExceptionHandler(HttpClientErrorException.class)
    ProblemDetail erreurMetier(HttpClientErrorException e) {
        return ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getResponseBodyAsString());
    }
}
