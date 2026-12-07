# Examen Systèmes Distribués - ENSET

**Étudiante :** EL ABBADI Fatima — II-BDCC — **Encadrant :** Pr. Mohamed YOUSSFI

POC bancaire : gestion des bénéficiaires et des virements.
Architecture micro-services pilotée par les événements, patterns **CQRS** & **Event Sourcing**
(Spring Boot, Spring Cloud, Axon Framework, Axon Server, Spring AI / MCP, Angular, Docker, GitHub Actions).

📄 **Rapport :** [docs/Rapport_ELABBADI_Fatima_Examen_SD.pdf](docs/Rapport_ELABBADI_Fatima_Examen_SD.pdf)

## Architecture technique

![Architecture](docs/diagrams/architecture.png)

## Modules

| Module | Rôle | Port |
|---|---|---|
| beneficiary-service | Gestion des bénéficiaires (CQRS / Event Sourcing) + serveur MCP | 8081 |
| transfer-service | Gestion des virements (CQRS / Event Sourcing) + serveur MCP | 8082 |
| chat-bot-service | Assistant conversationnel (Spring AI, client MCP) | 8083 |
| discovery-service | Eureka Server | 8761 |
| config-service | Configuration centralisée (Spring Cloud Config) | 9999 |
| gateway-service | Spring Cloud Gateway (réactive) | 8888 |
| frontend | Angular 21 + Bootstrap 5 | 4200 |
| Axon Server | Event Store + bus de messages | 8024 / 8124 |

## Diagramme de classes

![Diagramme de classes](docs/diagrams/class-diagram.png)

## Flux CQRS / Event Sourcing

![Flux CQRS](docs/diagrams/cqrs-flow.png)

## États d'un virement

![États d'un virement](docs/diagrams/transfer-states.png)

## Sécurité proposée (OAuth2 / OIDC - Keycloak)

![Sécurité](docs/diagrams/security.png)

## Lancement

```bash
mvn -DskipTests package              # jars
cd frontend && ng build && cd ..     # build Angular
docker compose up -d --build         # deploiement complet
```

| URL | Service |
|---|---|
| http://localhost:4200 | Application web |
| http://localhost:8888 | API Gateway |
| http://localhost:8761 | Eureka |
| http://localhost:8024 | Axon Server |

> La clé OpenAI est lue depuis la variable d'environnement `OPENAI_API_KEY` (ou un fichier `.env` non versionné).

## CI/CD

Workflow GitHub Actions `.github/workflows/ci-cd.yml` : build & tests backend → build & tests frontend → build des images Docker, déploiement et smoke test.
