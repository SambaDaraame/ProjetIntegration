# Plateforme Banque

## Architecture
```mermaid
flowchart LR
  A[Agent IA] -->|MCP stdio| M[Serveur MCP]
  M -->|REST :8088| G[Gateway]
  G -->|/banque| I[WSO2 MI :8290]
  I -->|SOAP| S[Service SOAP]
  M -->|webhook| N[n8n] --> E[Mailpit]
  G --> MS[Microservices clients / comptes / virements]
  MS --- EU[Eureka]
  MS --- DB[(PostgreSQL)]
```

## Lancement
Construire d'abord le .car du projet MI, puis à la racine :

    docker compose up -d --build

Limite : le service SOAP (en mémoire) et les microservices (PostgreSQL) ont des soldes distincts.
L'événement Kafka (bonus) n'est pas implémenté.
