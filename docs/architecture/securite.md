# Proposition de sécurité

Le POC tourne sur un environnement de démonstration avec des données fictives. Les ports publiés par Compose sont liés à l’interface locale. Les outils MCP disponibles sont limités aux requêtes métier. Les contrôles suivants constituent l’architecture de sécurité proposée.

![Flux OIDC et contrôles distribués](securite.svg)

## Identité et authentification

Keycloak héberge le realm bancaire. Angular est un client public avec redirections exactes et Authorization Code Flow avec PKCE S256. Le navigateur crée un vérificateur aléatoire, transmet son challenge et conserve le vérificateur jusqu’à l’échange. Il contrôle `state` et `nonce`. Keycloak authentifie l’utilisateur et émet un code à usage unique. Angular présente le code et le vérificateur au point de terminaison de jetons. Il transmet ensuite un JWT d’accès de courte durée à la Gateway via `Authorization: Bearer`. Prévoir une session avec jeton en mémoire et rotation des jetons d’actualisation adaptée à la politique de la banque. Activer la MFA pour les comptes privilégiés.

## Validation distribuée et autorisation

La Gateway valide d’abord le jeton, limite le débit et route la requête. Chaque service métier Spring Security Resource Server valide indépendamment la signature issue de JWKS, l’émetteur, l’audience ciblée, l’expiration et la période de validité. Les rôles contrôlés par Keycloak sont convertis en autorités. Le rôle CLIENT autorise la gestion de ses propres bénéficiaires et la consultation ou l’annulation de ses virements en attente. Le rôle ADMIN autorise les opérations explicitement approuvées comme l’exécution et le rejet dans le périmètre de l’opérateur. Les autorisations sont vérifiées au niveau HTTP et dans les handlers métier. Enregistrer les opérations privilégiées dans un journal d’audit.

L’identité propriétaire provient du claim `sub`. Le bénéficiaire, le compte source et le virement portent cet identifiant dans les commandes et les événements. Les projections incluent le propriétaire. Les lectures par identifiant et les listes filtrent ce champ côté serveur. Les recherches sans résultat légitime renvoient 404 pour éviter les fuites d’existence. Le service virement vérifie le rattachement du bénéficiaire et du compte source au client authentifié avant création. Le transport Axon interne est réservé aux identités de service autorisées. Les messages assurent la propagation et la vérification de l’identité métier issue d’un appel authentifié.

## Communications et MCP

HTTPS protège le navigateur et les API. TLS et éventuellement mTLS protègent les liens internes, y compris Axon. Les points d’accès à Eureka, Config, Axon et aux projections restent dans le réseau privé avec authentification de service et règles de segmentation. L’interface de supervision exige une identité d’opérateur. Restreindre les origines CORS au domaine autorisé.

Le chatbot reçoit le JWT validé puis utilise un échange de jeton auprès de Keycloak pour obtenir une identité déléguée à audience MCP et portée `bank:read`. Les deux serveurs MCP vérifient la portée, le propriétaire de la donnée et l’identité du service appelant. Ils publient une liste fixe d’outils de lecture et contrôlent les arguments. Les outils ne disposent pas de commande ni de compte SQL d’écriture. Borner le nombre de résultats et les durées. Traiter les descriptions et les résultats comme des données non fiables dans les prompts. Réduire les informations transmises au modèle et choisir un fournisseur et une rétention conformes à la politique interne.

## Secrets, données et validation

Conserver les clés et identifiants dans Vault ou le gestionnaire de secrets de la plateforme. Utiliser des identités de charge et des secrets courts et rotatifs. Exclure les secrets et fichiers de configuration locale de Git et des images. Chiffrer les volumes Axon, les projections et les sauvegardes bancaires. Tokeniser les RIB dans les événements en production et ne conserver que des valeurs réduites dans les vues de liste. Réserver le RIB complet aux écrans et rôles autorisés. Masquer les données bancaires dans les traces, réponses du chatbot et captures. Concevoir la rétention, la sauvegarde et l’effacement autour de la nature immuable de l’Event Store.

Valider les DTO et les règles dans les agrégats. Utiliser des requêtes paramétrées et l’échappement Angular standard. Contrôler taille, format et listes de valeurs. Limiter les requêtes, appliquer des politiques d’accès réseau, surveiller les refus et vérifier régulièrement les dépendances.

## Vérifications à effectuer lors d’une mise en œuvre

Vérifier qu’un token absent, expiré ou à audience incorrecte reçoit 401, qu’un rôle insuffisant reçoit 403 et que deux clients ne peuvent pas accéder à leurs objets mutuels. Contrôler qu’aucune commande n’est publiée en cas de refus. Tester la rotation de clé, la révocation des sessions, l’isolation des ports internes et le refus d’un client MCP dépourvu de la portée de lecture. Ces contrôles décrivent la cible de sécurité.
