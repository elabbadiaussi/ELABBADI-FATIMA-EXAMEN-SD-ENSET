# Rapport – Examen Systèmes Distribués (ENSET)

**Étudiante :** ELABBADI Fatima
**Repository :** https://github.com/elabbadiaussi/ELABBADI-FATIMA-EXAMEN-SD-ENSET

---

## 1. Préparation

- Repository GitHub privé `ELABBADI-FATIMA-EXAMEN-SD-ENSET` (rendu public à la fin de l'épreuve).
- Projet Maven parent (`packaging pom`) avec un module par micro-service.
- Axon Server déployé via Docker Compose (Event Store + bus de messages).

![Repo GitHub](screens/P0_01_repo_github_prive.png)
![Axon Server](screens/P0_05_axon_dashboard.png)

---

## 2. Architecture technique et diagramme de classes

### 2.1 Architecture technique

![Architecture technique](diagrams/architecture.png)

L'application est un système distribué basé sur une architecture micro-services pilotée par les événements :

- **Frontend Angular** : interface web, qui appelle uniquement la passerelle.
- **gateway-service** (Spring Cloud Gateway réactif) : point d'entrée unique ; route les requêtes vers les services grâce à la découverte (`lb://NOM-SERVICE`).
- **discovery-service** (Eureka) : enregistrement et découverte des micro-services.
- **config-service** (Spring Cloud Config) : configuration centralisée de tous les services.
- **beneficiary-service** et **transfer-service** : chaque service est découpé en deux parties indépendantes selon le pattern **CQRS** :
  - **partie Command** : un contrôleur REST envoie des commandes via le `CommandGateway` ; l'**agrégat** vérifie les règles métier (validité du RIB, montant > 100 DH, solde suffisant, transitions d'état) puis émet des **événements** ;
  - **partie Query** : des `EventHandler` construisent une projection (read model) en base H2, et des `QueryHandler` répondent aux requêtes de lecture.
- **Event Sourcing** : l'état des agrégats n'est pas stocké en base ; il est reconstruit à partir de la suite des événements conservés dans l'**Event Store d'Axon Server**.
- **Axon Server** : joue à la fois le rôle de bus de messages (commandes, événements, requêtes) et d'Event Store.
- **chat-bot-service** : assistant conversationnel (Spring AI) qui, via le protocole **MCP**, appelle les outils exposés par la partie Query des services métier.

### 2.2 Diagramme de classes global

![Diagramme de classes](diagrams/class-diagram.png)

- `BeneficiaryAggregate` / `TransferAggregate` : modèles d'écriture (Event Sourcing).
- `Beneficiary` / `Transfer` : entités JPA du modèle de lecture.
- Un virement référence un bénéficiaire par `beneficiaryId` (relation 1 → 0..*).
- `TransferStatus` porte les transitions autorisées : `PENDING → EXECUTED | REJECTED | CANCELED` ; les états `EXECUTED`, `REJECTED` et `CANCELED` sont finaux.

---

## 3. Service de gestion des bénéficiaires (`beneficiary-service`)

### 3.1 Conception CQRS / Event Sourcing

| Partie | Éléments |
|---|---|
| Commandes | `CreateBeneficiaryCommand`, `UpdateBeneficiaryCommand`, `DeleteBeneficiaryCommand` |
| Agrégat | `BeneficiaryAggregate` (`@Aggregate`, `@CommandHandler`, `@EventSourcingHandler`) |
| Événements | `BeneficiaryCreatedEvent`, `BeneficiaryUpdatedEvent`, `BeneficiaryDeletedEvent` |
| Projection | `BeneficiaryProjection` (`@EventHandler` → table H2 `BENEFICIARY`) |
| Requêtes | `GetAllBeneficiariesQuery` (filtre par mot-clé), `GetBeneficiaryByIdQuery` (`@QueryHandler`) |
| API Command | `POST/PUT/DELETE /commands/beneficiaries`, `GET /commands/beneficiaries/{id}/events` |
| API Query | `GET /queries/beneficiaries`, `GET /queries/beneficiaries/{id}` |

### 3.2 Règles métier

À la création et à la modification, l'agrégat vérifie que :
- le nom est obligatoire, et le prénom aussi pour une personne **physique** ;
- le type de personne est renseigné (`PHYSIQUE` ou `MORALE`) ;
- le **RIB est valide** : la méthode privée `isRibValid()` simule l'appel au service REST de validation (24 chiffres attendus).

Si une règle n'est pas respectée, la commande est rejetée et **aucun événement n'est émis**.

### 3.3 Tests

Tests unitaires avec `AggregateTestFixture` (given / when / expect) :

![mvn test](screens/Q3_01_mvn_test.png)

Tests fonctionnels via Swagger :

![Création OK](screens/Q3_03_create_ok.png)
![RIB invalide](screens/Q3_04_rib_invalide.png)
![Liste](screens/Q3_05_list.png)
![Event Store](screens/Q3_06_events.png)
![Axon Server](screens/Q3_07_axon_dashboard.png)
![H2](screens/Q3_08_h2_console.png)

> **Event Sourcing :** au redémarrage du service, la base H2 (en mémoire) est vide ; la projection rejoue les événements stockés dans Axon Server et reconstruit automatiquement le modèle de lecture.

---

## 4. Service de gestion des virements (`transfer-service`)

### 4.1 Conception CQRS / Event Sourcing

| Partie | Éléments |
|---|---|
| Commandes | `CreateTransferCommand`, `ExecuteTransferCommand`, `RejectTransferCommand`, `CancelTransferCommand` |
| Agrégat | `TransferAggregate` |
| Événements | `TransferCreatedEvent`, `TransferStatusChangedEvent` (ancien état, nouvel état, motif) |
| Projection | `TransferProjection` → table H2 `TRANSFER` |
| Requêtes | `GetAllTransfersQuery` (filtre par état), `GetTransferByIdQuery`, `GetTransfersByBeneficiaryQuery` |
| API Command | `POST /commands/transfers`, `PUT /commands/transfers/{id}/execute | reject | cancel`, `GET /commands/transfers/{id}/events` |
| API Query | `GET /queries/transfers?status=`, `GET /queries/transfers/{id}`, `GET /queries/transfers/beneficiary/{id}` |

### 4.2 Règles métier à la création

- le montant doit être **strictement supérieur à 100 DH** ;
- le **solde du compte source doit couvrir le montant** : la méthode privée `checkBalance()` simule le service de consultation du solde (solde simulé : 50 000 DH) ;
- le RIB du compte débité doit être valide et le bénéficiaire renseigné ;
- un virement **NORMAL** est créé à l'état `PENDING` ; un virement **INSTANTANE** est créé puis exécuté immédiatement (`PENDING → EXECUTED`).

### 4.3 Transitions d'état

| État actuel | Transitions autorisées |
|---|---|
| `PENDING` | `EXECUTED`, `REJECTED`, `CANCELED` |
| `EXECUTED` | aucune (état final) |
| `REJECTED` | aucune (état final) |
| `CANCELED` | aucune (état final) |

Les transitions sont définies dans `TransferStatus.canTransitionTo()` et vérifiées par l'agrégat avant d'émettre `TransferStatusChangedEvent`. Une transition interdite lève une `IllegalStateException`.

### 4.4 Tests

![mvn test](screens/Q4_01_mvn_test.png)
![Création OK](screens/Q4_02_create_ok.png)
![Montant ≤ 100](screens/Q4_03_montant_invalide.png)
![Solde insuffisant](screens/Q4_04_solde_insuffisant.png)
![Exécution](screens/Q4_05_execute.png)
![Transition interdite](screens/Q4_06_transition_interdite.png)
![Event Store](screens/Q4_07_events.png)
![Liste](screens/Q4_08_list.png)


---

## 6. Services techniques

| Service | Technologie | Port | Rôle |
|---|---|---|---|
| `discovery-service` | Eureka Server | 8761 | Enregistrement et découverte des micro-services |
| `config-service` | Spring Cloud Config Server (mode *native*, dossier `config-repo`) | 9999 | Configuration centralisée |
| `gateway-service` | Spring Cloud Gateway (version réactive, WebFlux) | 8888 | Point d'entrée unique, routage `lb://` via Eureka, CORS |

### 6.1 Configuration centralisée
Le dossier `config-repo` contient un fichier `application.properties` commun (Eureka, Axon Server, Actuator) et un fichier par service (`beneficiary-service.properties`, `transfer-service.properties`, `gateway-service.properties`). Chaque service importe sa configuration au démarrage :
`spring.config.import=optional:configserver:http://localhost:9999`

![Config server](screens/Q6_01_config_beneficiary.png)

### 6.2 Découverte des services
Chaque micro-service est un client Eureka et s'enregistre auprès de `discovery-service`.

![Eureka](screens/Q6_02_eureka.png)

### 6.3 Passerelle API
Routes définies dans le gateway :

| Chemin | Service cible |
|---|---|
| `/commands/beneficiaries/**`, `/queries/beneficiaries/**` | `lb://BENEFICIARY-SERVICE` |
| `/commands/transfers/**`, `/queries/transfers/**` | `lb://TRANSFER-SERVICE` |
| `/chat/**` | `lb://CHAT-BOT-SERVICE` |

Les routes dynamiques (`discovery.locator`) sont également activées : `http://localhost:8888/<nom-service>/...`.

![Gateway bénéficiaires](screens/Q6_03_gateway_beneficiaries.png)
![Gateway virements](screens/Q6_04_gateway_transfers.png)


---

## 5. Assistant conversationnel (`chat-bot-service`) et protocole MCP

### 5.1 Principe
- Chaque service métier embarque un **serveur MCP** (Spring AI `spring-ai-starter-mcp-server-webmvc`, transport SSE `/sse`) qui expose des **outils de lecture** (`@Tool`). Ces outils passent par le `QueryGateway` d'Axon : ils utilisent uniquement la **partie Query** (CQRS).
- Le `chat-bot-service` est un **client MCP** (`spring-ai-starter-mcp-client`) : au démarrage, il se connecte aux deux serveurs MCP, découvre leurs outils et les fournit au LLM (OpenAI `gpt-4o-mini`) via `ChatClient.defaultToolCallbacks(...)`.
- Le LLM décide lui-même quel outil appeler en fonction de la question de l'utilisateur.

| Serveur MCP | Outils |
|---|---|
| `beneficiary-service` | `listBeneficiaries(keyword)`, `getBeneficiaryById(id)` |
| `transfer-service` | `listTransfers(status)`, `getTransferById(id)`, `listTransfersByBeneficiary(beneficiaryId)` |

### 5.2 Sécurité de la clé API
La clé OpenAI n'est jamais écrite dans le code ni dans le dépôt : elle est lue depuis la variable d'environnement `OPENAI_API_KEY`.

### 5.3 Tests
- `GET /chat/tools` : liste des outils MCP découverts
- `GET /chat/ask?question=...` (directement ou via la gateway : `http://localhost:8888/chat/ask?question=...`)

![Outils MCP](screens/Q5_01_tools.png)
![Question bénéficiaires](screens/Q5_02_chat_beneficiaires.png)
![Question virements](screens/Q5_03_chat_virements.png)
![Via gateway](screens/Q5_04_chat_gateway.png)


---

## 7. Interface web (Angular)

Frontend **Angular 21** (composants *standalone*, *signals*, nouveau *control flow* `@if/@for`) + **Bootstrap 5**. Toutes les requêtes passent par la **gateway** (`http://localhost:8888`) ; le CORS est géré au niveau de la gateway (`CorsWebFilter`).

| Page | Fonctionnalités |
|---|---|
| Bénéficiaires | Indicateurs, formulaire d'ajout (physique / morale), liste, recherche, suppression |
| Virements | Indicateurs par état, création (normal / instantané), filtre par état, actions Exécuter / Rejeter / Annuler (uniquement si `PENDING`) |
| Assistant IA | Chat avec le `chat-bot-service` (Spring AI + MCP) |

Les erreurs métier renvoyées par les agrégats (RIB invalide, montant ≤ 100 DH, solde insuffisant, transition interdite) sont affichées à l'utilisateur.

![Bénéficiaires](screens/Q7_01_beneficiaires.png)
![Erreur RIB](screens/Q7_02_erreur_rib.png)
![Virements](screens/Q7_03_virements.png)
![Erreur montant](screens/Q7_04_erreur_montant.png)
![Assistant](screens/Q7_05_chat.png)

---

## 8. Pipeline DevOps

### 8.1 Conteneurisation
- Un `Dockerfile` par micro-service (image `eclipse-temurin:21-jre` + jar construit par Maven).
- Frontend : `nginx:alpine` qui sert le build Angular (`nginx.conf` avec redirection SPA vers `index.html`).
- `docker-compose.yml` : déploie **Axon Server**, discovery, config, les 3 services métier, la gateway et le frontend dans un même réseau Docker. Les adresses sont injectées par variables d'environnement (`CONFIG_URL`, `DISCOVERY_URL`, `AXON_SERVER`, `*_MCP_URL`). La clé OpenAI est lue depuis l'environnement / un fichier `.env` non versionné.

```bash
mvn -DskipTests package            # jars
cd frontend && ng build && cd ..   # build Angular
docker compose up -d --build       # deploiement
```

![docker compose ps](screens/Q8_01_docker_ps.png)
![Eureka (Docker)](screens/Q8_02_eureka_docker.png)
![Application (Docker)](screens/Q8_03_app_docker.png)

### 8.2 Intégration et déploiement continus (GitHub Actions)
Fichier `.github/workflows/ci-cd.yml`, déclenché à chaque `push` / `pull request` sur `main` :

| Job | Étapes |
|---|---|
| `backend` | JDK 21 → `mvn -B verify` (compilation + tests unitaires des agrégats) → archivage des jars |
| `frontend` | Node 22 → `npm ci` → `ng test` → `ng build` → archivage |
| `deploy` | Récupère les artefacts → `docker compose build` → `docker compose up -d` → *smoke test* via la gateway → arrêt |

![GitHub Actions](screens/Q8_04_github_actions.png)

---

## 9. Proposition de sécurité du système distribué

### 9.1 Authentification : OAuth2 / OpenID Connect avec Keycloak
- **Keycloak** joue le rôle de serveur d'autorisation (*Identity Provider*) : realm `ebank`, client public `ebank-frontend` (Angular) et client confidentiel `ebank-gateway`.
- Le frontend utilise le flux **Authorization Code + PKCE** (bibliothèque `keycloak-angular` / `angular-oauth2-oidc`) : l'utilisateur s'authentifie sur Keycloak et l'application reçoit un **access token JWT** (courte durée) et un *refresh token*.
- Un *interceptor* HTTP Angular ajoute l'en-tête `Authorization: Bearer <token>` à chaque requête.
- Possibilité d'activer le **MFA** (OTP) dans Keycloak pour les opérations sensibles.

### 9.2 Contrôle des accès
- La **gateway** et chaque micro-service sont des **Resource Servers** Spring Security (`spring-boot-starter-oauth2-resource-server`) : ils valident la signature du JWT via la clé publique de Keycloak (`jwk-set-uri`), son expiration et son émetteur.
- **RBAC** à partir des rôles Keycloak (`realm_access.roles`) convertis en `GrantedAuthority` :
  - `CLIENT` : consulter ses bénéficiaires/virements, créer un bénéficiaire, créer/annuler un virement ;
  - `AGENT` / `ADMIN` : exécuter ou rejeter un virement, consulter l'Event Store.
- Règles déclarées avec `@PreAuthorize("hasRole('ADMIN')")` sur les endpoints de commande et des règles par chemin dans la `SecurityWebFilterChain` de la gateway.
- **Contrôle au niveau des données** : l'identifiant de l'utilisateur (`sub` du JWT) est propagé dans les métadonnées des commandes Axon ; l'agrégat vérifie que le compte débité appartient bien à l'utilisateur.
- Le **chatbot** n'expose que des outils MCP **en lecture** ; il transmet le token de l'utilisateur aux serveurs MCP afin de ne retourner que ses propres données.

### 9.3 Protection des communications entre services
- **HTTPS/TLS** de bout en bout : certificat sur la gateway ; **mTLS** entre micro-services (ou via un *service mesh* comme Istio/Linkerd en Kubernetes).
- **Axon Server** : activation du contrôle d'accès (`axoniq.axonserver.accesscontrol.enabled=true`) avec un **token** par application et TLS sur le port gRPC 8124.
- **Propagation du token** entre services (*token relay* de Spring Cloud Gateway) ou *client credentials* pour les appels service-à-service.
- Les services métier ne sont **pas exposés** directement : seul le port de la gateway est publié ; les autres ne sont accessibles que dans le réseau Docker interne.
- **Secrets** (clé OpenAI, secrets Keycloak, mots de passe BD) : variables d'environnement / Docker secrets / Vault, jamais dans le dépôt Git.
- **Protection de la gateway** : CORS restreint au domaine du frontend, *rate limiting* (`RequestRateLimiter` + Redis), en-têtes de sécurité, journalisation et traçabilité (l'Event Store fournit un audit complet de toutes les opérations).
