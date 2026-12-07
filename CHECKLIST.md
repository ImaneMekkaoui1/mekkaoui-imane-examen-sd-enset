# Tableau de conformité

Le sujet comporte deux pages et neuf questions. Les états de cette grille reposent sur les essais consignés dans [VALIDATION.md](VALIDATION.md).

| Question | Exigence du professeur | Implémentation | Fichiers | Preuve | Statut |
|---|---|---|---|---|---|
| 1 | Dépôt privé nommé, commits réguliers, modules Maven, rapport, Sheet et Classroom | Dépôt existant renommé et privé, commits horodatés, parent Maven, captures | `pom.xml`, `docs/report/` | Git et GitHub, figure 31 | PARTIEL. Sheet, Classroom et passage public à effectuer. Cadence de 15 minutes approximative. |
| 2 | Architecture et diagramme de classes global | Cinq diagrammes Mermaid et SVG | `docs/architecture/` | Figures 01 et 02 | VALIDÉ |
| 3 | Services bénéficiaires, CQRS, Event Sourcing, validation RIB | Agrégat, événement, projection H2 et API QueryGateway | `beneficiary-service/` | Fixtures Axon et HTTP 202, 400, 422 | VALIDÉ |
| 4 | Services virements, seuil, solde et transitions | Agrégat BigDecimal, requête bénéficiaire Axon interservices, quatre événements et projection H2 | `transfer-service/` | Fixtures Axon, tests API, événements Axon, figure 18 | VALIDÉ |
| 5 | Chatbot connecté aux lectures MCP | Deux serveurs Streamable HTTP, client Spring AI et Ollama | `chat-bot-service/`, `*McpTools.java` | Six outils appelés. Les cinq questions sont recoupées avec les lectures API. Figure 21 | VALIDÉ |
| 6 | Eureka, Gateway réactive, Config Server | Eureka, WebFlux et routes lb://, Config natif, Axon Server Docker | `discovery-service/`, `gateway-service/`, `config-service/`, `config-repo/` | Quatre clients Eureka, source de configuration distante, CORS, appels via Gateway | VALIDÉ |
| 7 | Interface Angular via Gateway | Dashboard, bénéficiaires, virements, assistant, attente des projections | `frontend/` | Build, 3 tests Vitest et parcours métier et assistant Playwright | VALIDÉ |
| 8 | Compilation, tests, conteneurs et déploiement automatisé | Dockerfiles, Compose, workflow, GHCR et SSH conditionnels | `docker-compose*.yml`, `.github/workflows/ci-cd.yml` | Huit conteneurs sains. Sept builds locaux et GitHub Actions réussis | VALIDÉ pour le POC. Publication GHCR et déploiement distant conditionnels. |
| 9 | Mécanismes de sécurité proposés | Keycloak, OAuth 2.0/OIDC, PKCE, JWT, RBAC, périmètre client, TLS et MCP | `docs/architecture/securite.md`, `securite.svg` | Document et diagramme relus | VALIDÉ pour la proposition |

## Outils et environnement

| Outil | Version constatée |
|---|---|
| JDK pour Maven et les services | 21.0.13 Homebrew |
| Maven | 3.10.0 |
| Node / npm | 24.20.0 / 11.19.0 |
| Angular CLI | 21.2, dépendance locale |
| Docker / Compose | 29.7.2 / 5.5.0 |
| Git / GitHub CLI | 2.50.1 / 2.106.1 |

Le fichier de l’énoncé reste local. La visibilité publique reste soumise à la confirmation de fin d’épreuve. Les deux premiers intervalles ont été de 22 min 12 s et 17 min 03 s.
