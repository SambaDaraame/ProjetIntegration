package com.banque.soap;

import com.banque.soap.gen.*;
import java.util.UUID;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class BanqueEndpoint {

    private static final String NS = "http://banque.com/soap";
    private final BanqueService service;

    public BanqueEndpoint(BanqueService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = NS, localPart = "addClientRequest")
    @ResponsePayload
    public AddClientResponse addClient(@RequestPayload AddClientRequest req) {
        long id = service.creerClient(
                new BanqueService.Client(req.getNom(), req.getPrenom(), req.getEmail()), req.getSoldeInitial());
        var res = new AddClientResponse();
        res.setClientId(id);
        res.setNumeroCompte("CPT" + id);
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "getSoldeRequest")
    @ResponsePayload
    public GetSoldeResponse getSolde(@RequestPayload GetSoldeRequest req) {
        var res = new GetSoldeResponse();
        res.setNumeroCompte(req.getNumeroCompte());
        res.setSolde(service.solde(req.getNumeroCompte()));
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "addTransferRequest")
    @ResponsePayload
    public AddTransferResponse addTransfer(@RequestPayload AddTransferRequest req) {
        var res = new AddTransferResponse();
        res.setNouveauSolde(service.transferer(req.getCompteSource(), req.getCompteDestination(), req.getMontant()));
        res.setTransactionId(UUID.randomUUID().toString());
        res.setStatut("OK");
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "addPaymentRequest")
    @ResponsePayload
    public AddPaymentResponse addPayment(@RequestPayload AddPaymentRequest req) {
        var res = new AddPaymentResponse();
        res.setNouveauSolde(service.debiter(req.getNumeroCompte(), req.getMontant()));
        res.setTransactionId(UUID.randomUUID().toString());
        res.setStatut("OK");
        return res;
    }
}
