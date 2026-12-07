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
