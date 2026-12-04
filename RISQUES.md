# Analyse des risques

| Domaine | Risque | Existant | Amélioration |
|---|---|---|---|
| Sécurité | API et webhooks sans authentification | Usage local | OAuth 2.1, TLS, ne publier que la gateway |
| Sécurité | Virement non voulu par l'agent | Confirmation MCP | Plafonds, code à usage unique |
| Sécurité | Secrets en clair dans compose | Valeurs de démonstration | Gestionnaire de secrets |
| Panne | SOAP, MI ou gateway en instance unique | Erreur 502 de MI | Réplicas, contrôles de santé |
| Panne | Perte des données SOAP au redémarrage | Aucun | Base de données |
| Panne | Notification perdue | Retry de l'e-mail dans n8n | File d'événements (Kafka) |
| Panne | Virement rejoué après délai dépassé | Pas de retry automatique | Clé d'idempotence |
| Charge | Service SOAP à méthodes synchronisées | Aucun | Verrous en base, plusieurs instances |
| Charge | PostgreSQL et n8n uniques | 2 instances de comptes-service | Pool, mode queue n8n, tests de charge |
