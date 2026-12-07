<h1>Gestion distribuée des bénéficiaires et des virements</h1>

<img src="docs/readme/banniere.svg" alt="Systèmes Distribués Agentiques, ENSET Mohammedia, Master SDIA" width="1280">

![Java 21, Spring Boot 3.5.13, Axon 4.12, MCP Streamable HTTP, Angular 21 et Docker Compose](docs/readme/technologies.svg)

**Imane Mekkaoui** · Master SDIA · ENSET Mohammedia<br>
**Examen de Systèmes Distribués Agentiques** · Pr. Mohamed Youssfi

[Démarrer le projet](#demarrage) · [Voir l’architecture](#architecture) · [Consulter les tests](#tests) · [Lire le rapport PDF](docs/report/Rapport_Examen_SD_Agentiques_Imane_Mekkaoui.pdf)

## Table des matières

| Sujet | Sections |
| --- | --- |
| Projet | [Présentation](#presentation) · [Technologies](#technologies) · [Structure du dépôt](#structure) |
| Conception | [Architecture](#architecture) · [Diagramme de classes](#classes) · [CQRS et Event Sourcing](#cqrs) |
| Fonctionnalités | [Bénéficiaires](#beneficiaires) · [Virements](#virements) · [Règles métier](#regles) · [Assistant MCP](#mcp) · [Interface Angular](#angular) |
| Infrastructure | [Discovery](#discovery) · [Config](#config) · [Gateway](#gateway) · [Docker Compose](#docker) · [CI/CD](#ci-cd) · [Sécurité](#securite) |
| Utilisation et évaluation | [Démarrage](#demarrage) · [API REST](#api) · [Tests](#tests) · [Conformité](#conformite) · [Limitations](#limites) |

<a name="presentation"></a>

## 1. Présentation du projet

Portail web bancaire de démonstration développé pour l’examen de Systèmes Distribués Agentiques du Pr. Mohamed Youssfi, Master SDIA, ENSET Mohammedia. Le portail permet d’enregistrer des bénéficiaires fictifs, de suivre des virements et de consulter les données via un assistant conversationnel.

## 2. Contexte et objectifs

Le POC démontre la séparation des écritures et des lectures par CQRS, la conservation de l’historique métier par Event Sourcing, l’intégration d’un assistant en lecture seule via MCP et le démarrage d’une architecture distribuée.

<a name="technologies"></a>

## 3. Technologies utilisées

| Couche | Technologies |
|---|---|
| Backend | Java 21, Maven, Spring Boot 3.5.13 |
| Services techniques | Spring Cloud 2025.0.2, Eureka, Config Server natif, Gateway WebFlux |
| Événements et lectures | Axon Framework 4.12.0, Axon Server 2024.2.0, JPA et deux bases H2 |
| Assistant | Spring AI 1.1.4, MCP Streamable HTTP, Ollama, Qwen2.5 3B par défaut |
| Frontend | Angular 21, TypeScript, HttpClient, Vitest, Playwright |
| Livraison | Docker Compose, GitHub Actions, GHCR facultatif |

Spring Boot fournit la gestion de ses versions. Le POM parent importe les BOM Spring Cloud, Spring AI et Axon.

<a name="architecture"></a>

## 4. Architecture technique

Angular passe par la Gateway WebFlux, qui résout les services via Eureka. Axon Server achemine les commandes et les requêtes Axon et conserve les événements. Les deux services métier alimentent chacun leur propre projection H2. Le chatbot accède aux lectures par les deux endpoints MCP internes.

![Architecture technique](docs/screenshots/01-technical-architecture.png)

*Figure 1. Composants, flux HTTP et MCP, et circulation des messages Axon.*

| Diagramme | Lecture |
| --- | --- |
| [Architecture technique](docs/architecture/architecture.svg) | Répartition des services et des bases |
| [Classes](docs/architecture/classes.svg) | Agrégats, contrôleurs, événements et projections |
| [CQRS](docs/architecture/cqrs.svg) | Création par commande et lecture après projection |
| [MCP](docs/architecture/mcp.svg) | Choix de l’outil, consultation et mise en forme |
| [Sécurité proposée](docs/architecture/securite.svg) | Authentification OIDC et contrôle des accès |

<a name="classes"></a>

## 5. Diagramme de classes global

![Diagramme de classes global](docs/screenshots/02-global-class-diagram.png)

*Figure 2. Contrôleurs, agrégats, projections, handlers de requêtes et outils MCP.*

<a name="structure"></a>

## 6. Structure du repository

```text
pom.xml
common-service/         Contrats Axon partagés et erreurs métier
beneficiary-service/    Commandes, projections et serveur MCP bénéficiaires
transfer-service/       Commandes, projections et serveur MCP virements
chat-bot-service/       Client MCP, modèle Ollama et API de conversation
discovery-service/     Eureka
gateway-service/       Passerelle WebFlux
config-service/        Config Server natif
config-repo/           Configuration des applications
frontend/              Portail Angular, tests et serveur Nginx
scripts/               Démarrage, vérifications et captures reproductibles
docs/                  Diagrammes, captures et rapport
.github/workflows/     Vérification, images et déploiement conditionnel
```

<a name="cqrs"></a>

## 7. Implémentation CQRS et Event Sourcing

Le `CommandGateway` transmet les commandes Axon. Chaque agrégat valide les règles puis publie un événement avec `AggregateLifecycle.apply()`. Les `@EventSourcingHandler` restituent l’état nécessaire aux décisions. Axon Server conserve et distribue les événements. Les processeurs de suivi alimentent H2 et y conservent leurs jetons. Une transaction de projection peut être rejouée en cas d’échec. Le `QueryGateway` répond à partir des projections. L’API répond `202` avec `Location` après acceptation de la commande et la lecture converge ensuite.

![Flux CQRS](docs/architecture/cqrs.svg)

![Recherche d’événements dans Axon Server](docs/screenshots/18-axon-events.png)

*Figure 3. Événements métier persistés, avec identifiant et séquence d’agrégat.*

<details>
<summary>Voir les connexions Axon et les projections H2</summary>

![Connexions à Axon Server](docs/screenshots/04-axon-server-dashboard.png)

*Applications métier connectées à Axon Server.*

![Requêtes SQL sur les deux bases et leurs jetons de suivi.](docs/screenshots/19-h2-projections.png)

*Requêtes SQL sur les deux bases et leurs jetons de suivi.*

</details>

<a name="beneficiaires"></a>

## 8. Microservice de gestion des bénéficiaires

`BeneficiaryAggregate` produit `BeneficiaryCreatedEvent`. Le prénom, le nom et le type sont obligatoires. `PHYSICAL` et `LEGAL` sont les deux valeurs acceptées. Le RIB marocain du POC est une chaîne de 24 chiffres, y compris les zéros initiaux. La méthode privée simule le contrôle de format, sans vérifier la clé de contrôle ni l’existence d’un compte auprès d’une banque.

![Refus du RIB invalide](docs/screenshots/08-invalid-rib-rejected.png)

*Figure 4. Le test HTTP reçoit un statut 422 pour un RIB trop court.*

<details>
<summary>Voir la création et la liste des bénéficiaires</summary>

![Création PHYSICAL acceptée avec HTTP 202.](docs/screenshots/07-beneficiary-creation-success.png)

*Création PHYSICAL acceptée avec HTTP 202.*

![Données projetées par le service bénéficiaires.](docs/screenshots/09-beneficiaries-list.png)

*Données projetées par le service bénéficiaires.*

</details>

<a name="virements"></a>

## 9. Microservice de gestion des virements

`TransferAggregate` vérifie l’existence du bénéficiaire par requête Axon interservices. La première publication crée un virement `PENDING`. Chaque commande d’état produit un événement distinct. Les lectures peuvent filtrer par bénéficiaire ou état.

![Création d’un virement](docs/screenshots/10-transfer-creation-success.png)

*Figure 5. Une commande valide reçoit le statut 202 et un identifiant de virement.*

<a name="regles"></a>

## 10. Règles métier et transitions d’état

Le montant est un `BigDecimal` strictement supérieur à 100 DH, avec deux décimales au plus. La simulation utilise un solde fixe de 10 000 DH par demande. Elle représente un contrôle de capacité et ne tient aucun grand livre. Un virement `NORMAL` ou `INSTANT` suit les mêmes transitions.

| État de départ | Action | État final |
|---|---|---|
| PENDING | Exécuter | EXECUTED |
| PENDING | Rejeter | REJECTED |
| PENDING | Annuler | CANCELED |

Les trois états finaux sont terminaux. Une transition depuis un état terminal reçoit HTTP 409. Une consultation ou une transition sur un virement absent reçoit HTTP 404. Un bénéficiaire inconnu à la création reçoit HTTP 404. Un montant invalide, un RIB invalide ou un solde insuffisant reçoit HTTP 422.

![Transition interdite](docs/screenshots/17-invalid-transition-rejected.png)

*Figure 6. Tentative d’annulation après exécution, rejetée avec HTTP 409.*

<details>
<summary>Examiner les refus et les états des virements</summary>

![Montant égal à 100 DH refusé.](docs/screenshots/11-invalid-amount-rejected.png)

*Montant égal à 100 DH refusé.*

![Montant supérieur au solde fictif refusé.](docs/screenshots/12-insufficient-balance.png)

*Montant supérieur au solde fictif refusé.*

![Virement visible avec l’état PENDING.](docs/screenshots/13-transfer-pending.png)

*Virement visible avec l’état PENDING.*

![État EXECUTED après la commande d’exécution.](docs/screenshots/14-transfer-executed.png)

*État EXECUTED après la commande d’exécution.*

![État REJECTED après la commande de rejet.](docs/screenshots/15-transfer-rejected.png)

*État REJECTED après la commande de rejet.*

![État CANCELED après la commande d’annulation.](docs/screenshots/16-transfer-canceled.png)

*État CANCELED après la commande d’annulation.*

</details>

<a name="mcp"></a>

## 11. Assistant conversationnel et protocole MCP

Le client synchrone Spring AI contacte `/mcp` sur les deux services métier. Il négocie une session, découvre les outils et transmet leurs descriptions à `ChatClient`. Les appels d’outils empruntent MCP Streamable HTTP. Ollama choisit le nom de l’outil et ses arguments. Le chatbot valide et met en forme les résultats structurés avec les montants en dirhams, les états réels et aucun RIB. L’interface affiche l’historique de la session Angular et les noms des outils consultés.

| Serveur | Outils |
|---|---|
| Bénéficiaires | `getAllBeneficiaries`, `getBeneficiaryById` |
| Virements | `getAllTransfers`, `getTransferById`, `getTransfersByBeneficiary`, `getTransfersByStatus` |

![Flux MCP](docs/architecture/mcp.svg)

![Échanges MCP](docs/screenshots/20-mcp-tools.png)

*Figure 7. Découverte et appels JSON-RPC des six outils sur les deux serveurs.*

![Conversation avec l’assistant](docs/screenshots/21-chatbot-conversation.png)

*Consultation d’un bénéficiaire fictif sélectionné, avec indication de l’outil MCP utilisé.*

<a name="discovery"></a>

## 12. Discovery Service

La Gateway, les deux services métier et le chatbot sont enregistrés comme clients Eureka.

![Tableau de bord Eureka](docs/screenshots/03-eureka-dashboard.png)

*Figure 8. Services clients enregistrés dans Eureka.*

<a name="config"></a>

## 13. Config Service

Le profil `native` sert le répertoire `config-repo`. Les quatre clients importent la configuration au démarrage et échouent si Config Server est indisponible. Le marqueur `configuration=config-repo` est observable sur `/actuator/info`.

![Configuration centralisée](docs/screenshots/05-config-server.png)

*Figure 9. Réponse de Config Server et propriété chargée par le service bénéficiaires.*

<a name="gateway"></a>

## 14. API Gateway

Les routes `lb://beneficiary-service`, `lb://transfer-service` et `lb://chat-bot-service` utilisent Spring Cloud LoadBalancer et Eureka. La Gateway est réactive, avec un réglage CORS pour l’origine Angular. Le navigateur appelle la Gateway via le proxy du serveur Angular ou via Nginx.

![Essai de routage](docs/screenshots/06-gateway-test.png)

*Figure 10. Une requête de lecture aboutit sur la projection métier via le port 8080.*

<a name="angular"></a>

## 15. Interface Angular

Le portail comporte un tableau de bord, deux écrans de gestion et la conversation. À la réception de HTTP 202, il interroge l’objet par identifiant jusqu’à retrouver la projection ou l’état attendu et propose un rafraîchissement si le délai expire.

![Tableau de bord Angular](docs/screenshots/22-angular-dashboard.png)

*Figure 11. Compteurs calculés à partir des lectures réelles.*

![Gestion des virements](docs/screenshots/24-transfers-interface.png)

*Figure 12. Actions disponibles pour les virements en attente et état final des virements traités.*

<details>
<summary>Voir les formulaires et les écrans du portail</summary>

![Répertoire et détail d’un bénéficiaire fictif.](docs/screenshots/23-beneficiaries-interface.png)

*Répertoire et détail d’un bénéficiaire fictif.*

![Formulaire d’ajout de bénéficiaire.](docs/screenshots/25-create-beneficiary-form.png)

*Formulaire d’ajout de bénéficiaire.*

![Formulaire de création de virement.](docs/screenshots/26-create-transfer-form.png)

*Formulaire de création de virement.*

![Interface de conversation avant envoi.](docs/screenshots/27-chatbot-interface.png)

*Interface de conversation avant envoi.*

</details>

<a name="docker"></a>

## 16. Docker et Docker Compose

Compose orchestre huit services. Les hôtes internes sont des noms DNS Compose. Axon conserve l’Event Store et ses métadonnées dans des volumes nommés. Chaque base H2 possède son propre volume. Les routes publiques de démonstration et les interfaces techniques sont liées à la boucle locale.

| Service | Port |
|---|---|
| Angular | 4200 |
| Gateway | 8080 |
| Beneficiary Service | 8081 interne ou en exécution Java locale |
| Transfer Service | 8082 interne ou en exécution Java locale |
| Chat Bot Service | 8083 interne ou en exécution Java locale |
| Eureka | 8761 |
| Config Server | 8888 |
| Axon UI et gRPC | 8024 et 8124 |

![Conteneurs du POC](docs/screenshots/29-docker-containers.png)

*Figure 13. État observé par Docker Compose.*

<a name="ci-cd"></a>

## 17. Pipeline CI/CD

GitHub Actions compile le réacteur Maven, exécute les tests backend, installe les dépendances verrouillées, teste et compile Angular puis construit les sept images. Activer `PUBLISH_IMAGES=true` pour les pousser vers GHCR par SHA.

Pour un déploiement, préparer un hôte Docker Compose avec le dépôt dans `/srv/enset`, l’accès Git et GHCR si nécessaire, la configuration du modèle Ollama et les ports locaux accessibles par tunnel ou reverse proxy HTTPS. Créer l’environnement GitHub `demonstration` et ses secrets `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY` et `DEPLOY_KNOWN_HOSTS`. Activer `DEPLOY_ENABLED=true`, puis lancer manuellement le workflow avec l’option `deploy`. Il synchronise le SHA exact, télécharge les images vérifiées et attend le démarrage avec `docker compose up --wait`.

![Pipeline GitHub Actions](docs/screenshots/30-github-actions.png)

*Compte rendu de l’exécution GitHub Actions. La vérification et les sept builds ont abouti. Le déploiement conditionnel a été ignoré.*

<a name="securite"></a>

## 18. Proposition de sécurité

L’architecture cible prévoit Keycloak et OpenID Connect avec Authorization Code et PKCE. Chaque microservice valide le JWT et vérifie le rôle et la propriété de la ressource. Les communications internes utilisent TLS, éventuellement mTLS. Les accès MCP utilisent une identité déléguée et une portée de lecture. Le POC publie des outils de consultation et les accès Compose locaux. Keycloak, le RBAC et TLS sont décrits dans la [proposition de sécurité](docs/architecture/securite.md).

<a name="demarrage"></a>

## 19. Installation et démarrage

Prérequis pour Compose. Docker Desktop ou Docker Engine avec Compose v2, Ollama et Python 3 pour les essais. Pour le développement local, ajouter un JDK 21, Maven 3.9+ et Node.js 24 avec npm.

```bash
cp .env.example .env
ollama pull qwen2.5:3b
docker compose config --quiet
docker compose up -d --build --wait
```

Ouvrir [Angular](http://localhost:4200), [Eureka](http://localhost:8761) et [Axon](http://localhost:8024). En cas d’erreur BuildKit `non-printable ASCII characters` dans un chemin macOS comportant des accents, effectuer le build dans un contexte ASCII, puis démarrer avec les images locales.

```bash
scripts/build-compose.sh
docker compose up -d --no-build --wait
```

En exécution locale, sélectionnez Java 21 dans `JAVA_HOME` avant de vérifier avec `mvn -v`. Sur ce Mac, le JDK Homebrew est sous `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`. Axon tourne dans Docker et les JVM utilisent `localhost`. Les modes Java local et Compose complet partagent des ports et s’utilisent séparément.

```bash
mvn -B verify
scripts/run-local.sh
(cd frontend && npm ci && npm start)
```

`OLLAMA_MODEL` sélectionne un modèle compatible avec les outils. `OLLAMA_URL` s’exporte pour le lancement Java. `OLLAMA_DOCKER_URL` se lit depuis `.env` avec le mode Compose. Docker Desktop utilise `http://host.docker.internal:11434`. Sur Linux, renseigner une adresse de l’hôte Ollama joignable depuis les conteneurs. Le projet ne demande aucune clé d’API. En Java local, `CONFIG_SERVER_URL`, `EUREKA_URL`, `AXON_SERVER`, `DATA_DIR`, `BENEFICIARY_MCP_URL` et `TRANSFER_MCP_URL` permettent de modifier les adresses et chemins. `FRONTEND_ORIGIN` configure CORS.

<a name="api"></a>

## 20. Documentation des API REST

Toutes les URLs ci-dessous sont relatives à la Gateway `http://localhost:8080`.

| Méthode et chemin | Effet |
|---|---|
| POST `/api/beneficiaries` | Créer avec `firstName,lastName,rib,personType` |
| GET `/api/beneficiaries` et `/api/beneficiaries/{id}` | Lister ou consulter |
| POST `/api/transfers` | Créer avec `beneficiaryId,sourceAccountRib,amount,description,date,transferType` |
| GET `/api/transfers` et `/api/transfers/{id}` | Lister ou consulter |
| GET `/api/transfers/beneficiary/{id}` | Filtrer par bénéficiaire |
| GET `/api/transfers/status/{status}` | Filtrer par état |
| POST `/api/transfers/{id}/execute`, `/reject` ou `/cancel` | Soumettre une transition |
| POST `/api/chat` | Envoyer `message` et éventuellement `beneficiaryId` |

```bash
curl -i http://localhost:8080/api/beneficiaries \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Nora","lastName":"Exemple fictif","rib":"000000000000000000000011","personType":"PHYSICAL"}'
```

<a name="tests"></a>

## 21. Résultats des tests

Les procédures et les résultats relevés figurent dans [VALIDATION.md](VALIDATION.md). Le script API utilise exclusivement des données fictives. Avec Compose, les ports MCP restent internes. Pour vérifier la partie HTTP sous Compose, lancer le script avec `SKIP_DIRECT_MCP=1`. Le script de conversation utilise le bénéficiaire préparé par le test API.

```bash
mvn -B verify
(cd frontend && npm ci && npm test && npm run build)
python3 scripts/verify_api.py
(cd frontend && npx playwright install chromium && npm run e2e)
python3 scripts/verify-chat.py
```

Activer `VERIFY_LLM=1` pour inclure la conversation dans Playwright et `CAPTURE_DIR=../docs/screenshots` depuis le frontend pour enregistrer les captures.

![Tests Maven](docs/screenshots/28-maven-tests.png)

*Figure 14. Résultats du réacteur Maven et des tests Axon et MCP.*

![Historique Git](docs/screenshots/31-git-commits.png)

*Historique Git capturé pendant la validation.*

<a name="conformite"></a>

## 22. Tableau de conformité avec les neuf questions de l’examen

Le [tableau de conformité détaillé](CHECKLIST.md) identifie l’implémentation, les fichiers, les preuves et le statut de chacune des neuf questions. Le [rapport académique](docs/report/Rapport_Examen_SD_Agentiques_Imane_Mekkaoui.pdf) suit le même ordre.

<a name="limites"></a>

## 23. Limitations éventuelles

Le solde et le contrôle RIB sont des simulations déterministes. Le modèle local dépend de la disponibilité d’Ollama. L’authentification, l’isolation par client et les mécanismes de production sont proposés à la question 9. Le déploiement nécessite un hôte et des secrets d’environnement.

## 24. Auteur

Imane Mekkaoui, Master SDIA, ENSET Mohammedia.
