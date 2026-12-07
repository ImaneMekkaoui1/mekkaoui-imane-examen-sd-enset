# Validation du POC

Les tests emploient des noms de démonstration et des RIB fictifs. Les procédures doivent être exécutées depuis la racine, sauf indication contraire.

| Objectif | Procédure | Attendu | Obtenu | Statut |
|---|---|---|---|---|
| Compiler les modules | `mvn -B verify` avec Java 21 | Réacteur complet | Compilation et package réussis. 26 tests unitaires et un test MCP en exécution avec services réels | VALIDÉ |
| Agrégat bénéficiaire | Fixtures Maven | Deux types et événement de création, refus RIB et champs manquants | 5 cas réussis | VALIDÉ |
| Agrégat virement | Fixtures Maven | Seuil, solde, bénéficiaire inconnu, trois transitions et neuf rejets après relecture | 19 cas réussis | VALIDÉ |
| Infrastructure technique | `scripts/run-local.sh`, `scripts/verify_api.py` | Services démarrés, Eureka, Config et Axon | Quatre clients Eureka UP, configuration distante lue, Axon sain | VALIDÉ |
| Routage Gateway et CORS | Script d’intégration API | Listes et prévol avec origine Angular | HTTP 200 et en-tête CORS attendu | VALIDÉ |
| Bénéficiaires | Script d’intégration API | 202 et lecture de la projection, 422 pour RIB invalide, 400 pour nom ou type invalide | Création PHYSICAL/LEGAL, détails, liste et rejets confirmés | VALIDÉ |
| Virements | Script d’intégration API | 202, PENDING, 422 pour 100 DH, 99,99 DH et solde insuffisant, 404 si bénéficiaire inconnu | Tous les statuts et données attendus obtenus | VALIDÉ |
| Transitions et filtres | Script d’intégration API | Trois transitions autorisées et trois refus, listes par état et bénéficiaire | HTTP 202, état projeté, puis HTTP 409 sur les états terminaux. Commande sur un virement absent refusée avec HTTP 404 | VALIDÉ |
| Event Store et H2 | Axon UI → Search, requêtes H2 en lecture seule | Événements de création et de transition, vues séparées et jetons | Événements et séquences visibles. Lecture SQL H2 réussie. Après redémarrage d’Axon et création de volumes H2 neufs, un virement antérieur est retrouvé | VALIDÉ |
| Protocole MCP | `python3 scripts/verify_api.py` | Handshake, catalogue exact et appels des six outils | Six résultats contenant les identifiants créés | VALIDÉ |
| Client Spring AI | `ENS_ET_MCP_BENEFICIARY=… ENS_ET_MCP_TRANSFER=… mvn -B -pl chat-bot-service test` | Le client intégré découvre et appelle les six outils | Un test d’intégration avec deux serveurs réels réussi | VALIDÉ |
| Chatbot de bout en bout | `python3 scripts/verify-chat.py` | Cinq questions avec les bonnes données, en DH et sans RIB | Cinq scénarios sur Compose réussis. Identifiants exacts, montants en DH, états vérifiés, aucun RIB. La mise en forme contrôlée corrige les erreurs de devise et de résumé observées au premier essai | VALIDÉ |
| Angular | `npm test`, `npm run build`, `npm run e2e` dans `frontend` | Build, gestion de la cohérence éventuelle et parcours navigateur | Build réussi, 3 tests Vitest et parcours Playwright avec conversation réelle sur Compose | VALIDÉ |
| Docker | `docker compose config --quiet`, `scripts/build-compose.sh` et `docker compose up --wait` | Configuration valide, sept images, huit conteneurs opérationnels | Compose valide, sept images construites localement et huit conteneurs sains. HTTP et conversation vérifiés dans Compose | VALIDÉ |
| GitHub Actions | Onglet Actions, exécution du workflow | Vérifications et sept builds | Étape verify et les sept builds réussis. Déploiement ignoré | VALIDÉ pour CI |
| Publication GHCR et déploiement | Exécution conditionnelle vers un hôte configuré | Images poussées et déploiement vérifié si activés | Environnement cible non fourni | NON VALIDÉ |
| Sécurité | Relecture de la proposition | Flux et contrôles décrits | Diagramme et dossier de sécurité présents | VALIDÉ pour la proposition |
