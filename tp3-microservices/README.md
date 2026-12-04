# TP3 - Microservices Spring Cloud

    docker compose up -d --build
    # Eureka : http://localhost:8761   Gateway : http://localhost:8088

    curl -i http://localhost:8088/comptes/CPT1/solde
    curl -i -H "Content-Type: application/json" -d '{"nom":"Diop","prenom":"Awa","email":"awa@example.com"}' http://localhost:8088/clients
    curl -i -H "Content-Type: application/json" -d '{"compteSource":"CPT1","compteDestination":"CPT2","montant":100}' http://localhost:8088/virements

Démonstration de panne : `sh demo-panne.sh`

Réinitialiser les soldes : `docker compose down -v`
