# Examen Systèmes Distribués - ENSET

**Étudiante :** ELABBADI Fatima

POC bancaire : gestion des bénéficiaires et des virements.
Architecture micro-services, CQRS & Event Sourcing (Spring Boot, Spring Cloud, Axon Framework, Axon Server).


## Modules

| Module | Rôle |
|---|---|
| beneficiary-service | Gestion des bénéficiaires (CQRS / Event Sourcing) |
| transfer-service | Gestion des virements (CQRS / Event Sourcing) |
| chat-bot-service | Assistant conversationnel (MCP) |
| discovery-service | Eureka Server |
| gateway-service | Spring Cloud Gateway (réactive) |
| config-service | Configuration centralisée |
| frontend | Angular |

## Lancement

```bash
docker compose up -d
```

- Axon Server dashboard : http://localhost:8024
