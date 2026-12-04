# Plateforme Banque - Projet final

Plateforme bancaire assemblant les TP 1 à 5 : service SOAP, API REST, microservices, orchestration et agent IA.

## Structure

| Dossier | Contenu | Technologies |
|---|---|---|
| `tp1-soap` | API SOAP : clients, solde, transferts, paiements | Spring Boot 4, Spring WS, JAXB |
| `tp2-mi` | API REST `/banque` devant le service SOAP | WSO2 Micro Integrator 4.6 |
| `tp3-microservices` | Clients, comptes, virements, Eureka, gateway | Spring Cloud, PostgreSQL |
| `tp4-n8n` | Virement contrôlé, notifications, erreurs, rapport | n8n, Mailpit |
| `tp5-mcp` | Serveur MCP pour agent IA | Python, SDK MCP |

## Architecture

```mermaid
flowchart LR
  A[Agent IA] -->|MCP stdio| M[Serveur MCP]
  M -->|REST| G[Gateway :8088]
  G -->|/banque| I[WSO2 MI :8290]
  I -->|SOAP| S[Service SOAP :8080]
  M -->|webhook| N[n8n :5678] --> E[Mailpit :8025]
  G -->|/clients /comptes /virements| MS[Microservices]
  MS --- EU[Eureka :8761]
  MS --- DB[(PostgreSQL)]
```

## Prérequis

- Docker Desktop
- JDK 21 ou plus et Maven
- Python 3.10 ou plus
- VS Code ou Claude Desktop (client MCP)

## Lancement

Depuis la racine du dépôt :

```bash
(cd tp2-mi && mvn clean package -DskipTests)
docker compose up -d --build
docker compose ps
```

| Service | Adresse |
|---|---|
| Gateway | http://localhost:8088 |
| WSDL SOAP | http://localhost:8080/ws/banque.wsdl |
| WSO2 MI | http://localhost:8290/banque |
| Eureka | http://localhost:8761 |
| n8n | http://localhost:5678 |
| Mailpit | http://localhost:8025 |

### Configuration de n8n (première utilisation)

1. Créer le compte local.
2. Créer un identifiant SMTP : hôte `mailpit`, port `1025`, sans SSL ni mot de passe.
3. Importer les fichiers de `tp4-n8n/workflows/`, un par workflow.
4. Associer l'identifiant SMTP aux nœuds e-mail.
5. Choisir « Gestion des erreurs » comme Error Workflow de « Virement controle ».
6. Publier les workflows.

### Serveur MCP

```bash
cd tp5-mcp
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

Ouvrir `tp5-mcp` dans VS Code, puis démarrer le serveur `banque` (`.vscode/mcp.json`).

## Tests

```bash
# Solde par la gateway, MI et SOAP
curl -i http://localhost:8088/banque/solde/CPT1

# Virement REST
curl -i -H 'Content-Type: application/json' \
  -d '{"compteSource":"CPT1","compteDestination":"CPT2","montant":100}' \
  http://localhost:8088/banque/transferts

# Virement orchestré par n8n
curl -i -H 'Content-Type: application/json' \
  -d '{"compteSource":"CPT1","compteDestination":"CPT2","montant":100,"email":"client@example.com"}' \
  http://localhost:5678/webhook/virement
```

- SOAP : importer `tp1-soap/soapui/banque-soapui-project.xml` dans SoapUI.
- Panne d'instance : `docker compose kill comptes-1`, appeler plusieurs fois `http://localhost:8088/virements/solde/CPT1`, puis `docker compose start comptes-1`.

## Scénario de démonstration

1. Demander à l'agent : « Consulte le solde de CPT1. »
2. Demander : « Vire 100 de CPT1 vers CPT2, email client@example.com. »
3. Confirmer le virement, puis montrer l'e-mail dans Mailpit.
4. Recommencer en refusant la confirmation : aucun débit.

## Choix techniques

- Confirmation obligatoire avant tout virement par l'agent.
- Pas de nouvelle tentative automatique sur les virements, pour éviter un double débit.
- Disjoncteur avec réponse de repli sur la consultation du solde.

## Limites

- Les données du service SOAP et des clients sont en mémoire.
- Le service SOAP et les microservices ont des soldes distincts.
- Pas d'authentification : usage local uniquement.
- Bonus non réalisés : événement Kafka et sécurisation Keycloak.

Analyse des risques : [RISQUES.md](RISQUES.md)