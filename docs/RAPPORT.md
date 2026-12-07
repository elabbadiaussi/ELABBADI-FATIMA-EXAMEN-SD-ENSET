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
