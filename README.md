# E-Bank, architecture microservices

Projet de **Zayd Kassimi**, module Architectures Micro Services, EMSI, professeur M. Mohamed Youssfi.

C'est une banque en ligne faite avec plusieurs petits services qui travaillent ensemble. Chaque service a un travail précis, sa propre base de données, et ils se parlent par REST, OpenFeign et Kafka. La sécurité est faite avec Keycloak et les tokens JWT. Il y a aussi un assistant IA, en REST, Telegram et Discord, qui répond aux questions sur les clients et les comptes grâce à MCP.

Technologies : Java 17, Spring Boot 3.4.2, Spring Cloud 2024.0.0, Eureka, OpenFeign, Resilience4j, Spring Cloud Gateway, Keycloak, Kafka, Spring Batch, Prometheus, Grafana, Spring AI et MCP, H2, Swagger.

## Les services

| Service | Port | Travail |
| :--- | :---: | :--- |
| discovery-service | 8761 | Eureka. Il connaît tous les services allumés. |
| customer-service | 8056 | Les clients. Créer et lister les clients. |
| ebank-service | 8053 | Les comptes bancaires. Il appelle customer-service avec OpenFeign. |
| operation-service | 8086 | Les opérations : débit, crédit, virement, historique. |
| credit-service | 8087 | Les demandes de crédit, la mensualité, le rapport Batch, les événements Kafka. |
| analytics-service | 8088 | Il lit les événements Kafka et donne les statistiques. |
| gateway-service | 8888 | La porte d'entrée unique. Elle vérifie le token et envoie vers le bon service. |
| ebank-bot | 8058 | L'assistant IA. REST, Telegram et Discord, avec les outils MCP. |
| Keycloak | 8080 | La sécurité. Realm ebank-realm, rôles CLIENT, AGENT, ADMIN. |
| Kafka | 9092 | Les événements du crédit, topic credit-events. |
| Prometheus | 9090 | Il récupère les métriques des services. |
| Grafana | 3000 | Les graphiques : requêtes, erreurs, latence, mémoire. |

## Schéma d'architecture

```mermaid
flowchart LR
    Client[Client / Postman] --> GW[gateway-service :8888]
    GW -->|vérifie le token| KC[Keycloak :8080<br/>CLIENT AGENT ADMIN]
    GW --> CU[customer-service :8056]
    GW --> EB[ebank-service :8053]
    GW --> OP[operation-service :8086]
    GW --> CR[credit-service :8087]
    GW --> AN[analytics-service :8088]
    EB -->|OpenFeign| CU
    OP -->|OpenFeign| EB
    CR -->|OpenFeign| CU
    CR -->|OpenFeign| EB
    CR -->|événements| KF[Kafka :9092]
    KF --> AN
    BOT[ebank-bot :8058<br/>IA + MCP] --> CU
    BOT --> EB
    EU[discovery-service :8761<br/>Eureka] -.-> CU
    EU -.-> EB
    EU -.-> OP
    EU -.-> CR
    EU -.-> AN
    EU -.-> GW
    PR[Prometheus :9090] --> GW
    PR --> CR
    PR --> EB
    GR[Grafana :3000] --> PR
```

## Comment lancer le projet

1. Lancer Docker : `docker compose up -d`. Ça démarre Keycloak, Zookeeper, Kafka, Prometheus et Grafana. Le realm Keycloak est importé automatiquement depuis `keycloak/ebank-realm.json`.
2. Lancer les services dans cet ordre, chacun dans son terminal avec `mvnw.cmd spring-boot:run` : discovery-service, customer-service, ebank-service, operation-service, credit-service, analytics-service, gateway-service, puis ebank-bot en dernier, car il se connecte aux outils MCP au démarrage.
3. Ouvrir Eureka : http://localhost:8761. Les 7 services doivent être UP.
4. Pour le bot, mettre les 3 clés en variables d'environnement sur la machine, jamais dans le code : `OPENAI_API_KEY`, `TELEGRAM_BOT_TOKEN`, `DISCORD_BOT_TOKEN`.

Utilisateurs de test Keycloak, mot de passe 1234 : `client1` rôle CLIENT, `agent1` rôle AGENT, `admin1` rôle ADMIN, `user1` rôles USER et CLIENT.

## Ce que demande le sujet, partie par partie

**Projet de base.** Customer-service et ebank-service, communication OpenFeign, Circuit Breaker Resilience4j avec réponse de secours, gateway, Eureka, Swagger. Puis l'assistant IA Spring AI avec MCP, en REST, Telegram et Discord.

**Suite V2.** Partie I, les comptes enrichis avec le client par OpenFeign, DTO et mapper. Partie II, operation-service avec débit, crédit, virement et historique, les soldes changent vraiment. Partie III, sécurité Keycloak, token JWT, 401 sans token et 200 avec token.

**Suite V3.** Partie 1, credit-service : cycle de vie d'une demande, PENDING puis APPROVED ou REJECTED, vérification du client et du compte par OpenFeign, mensualité par la formule d'amortissement, règles simples écrites dans le code, montant entre 1 et 500000, durée entre 6 et 84 mois, taux entre 0 et 20 pour cent, approbation refusée si la mensualité dépasse 40 pour cent du revenu. Chaque création et chaque changement de statut envoie un événement Kafka. Partie 2, rôles Keycloak CLIENT, AGENT, ADMIN, endpoints sensibles protégés par JWT, approbation réservée à AGENT et ADMIN. Partie 3, observabilité Actuator et Micrometer sur 6 services, Prometheus et Grafana avec requêtes, erreurs, latence et mémoire. Partie 4, job Spring Batch qui écrit le rapport `report/credit-report.csv` : total, statuts, montant total, taux d'acceptation. Partie 5, analytics-service qui consomme le topic Kafka credit-events et compte par type, statut et jour, endpoint `/analytics/summary`. Partie 6, démonstration avec la collection Postman complète dans `postman/ebank-suite-v3.postman_collection.json`. Partie 7, extension choisie : l'assistant IA.

## Rapport court : choix, difficultés, limites

**Choix.** Le service opérations de la V2 est gardé et le service crédit de la V3 est ajouté à côté, car les opérations de compte et les demandes de crédit sont deux métiers différents. Les règles d'approbation du crédit sont simples et écrites dans le code. Analytics est un consommateur Kafka séparé, comme ça les statistiques ne ralentissent jamais la création d'un crédit. La démonstration utilise Postman, ce que le sujet accepte à la place d'un frontend.

**Difficultés.** Trois vrais problèmes pendant les tests en direct du 28 décembre 2026. Un, le conteneur Keycloak créé pour la V2 ignorait la réimportation du realm, donc les nouveaux utilisateurs client1 et agent1 n'existaient pas et les tokens échouaient. Recréer seulement le conteneur Keycloak a forcé un import propre. Deux, le PC s'est mis en veille 19 minutes et les bases H2 en mémoire ont été détruites, le service comptes répondait 500. Redémarrer les services a recréé les tables et les données. Trois, les clés du bot ont été régénérées et mises en variables d'environnement sur la machine seulement, jamais dans le code ni dans Git.

**Limites.** Les bases H2 en mémoire perdent leurs données au redémarrage, un vrai déploiement utiliserait PostgreSQL par service. Les compteurs analytics vivent en mémoire et repartent à zéro au redémarrage. Les logs structurés avec correlation id ne sont pas faits. Swagger, la console H2, health et MCP restent ouverts pour la démonstration en classe, les endpoints métier demandent un token JWT.

## Toutes les captures, expliquées une par une

Chaque capture vient d'un test réel sur la machine. Pour chaque image : ce que c'est, l'image, puis une phrase simple.

**Capture 1, Eureka, les 5 premiers services.** C'est le tableau Eureka. Il montre les 5 services de la première partie du projet, tous allumés : discovery, customer, ebank, gateway et le bot. Eureka sert à savoir quels services sont vivants et où ils sont.

![Eureka, les 5 premiers services](docs/screenshots/01-eureka-5-services.png)

*Eureka, les 5 premiers services.*

**Capture 2, Swagger du service client.** C'est la documentation automatique du service client, port 8056. On voit les endpoints pour lister et créer les clients. Swagger sert à tester l'API dans le navigateur, sans Postman.

![Swagger du service client](docs/screenshots/02-swagger-customer-8056.png)

*Swagger du service client.*

**Capture 3, Swagger du service comptes.** C'est la documentation du service comptes, port 8053. On voit les endpoints des comptes bancaires : lister, créer, débit et crédit.

![Swagger du service comptes](docs/screenshots/03-swagger-ebank-8053.png)

*Swagger du service comptes.*

**Capture 4, Comptes enrichis par OpenFeign.** C'est la réponse des comptes avec le client dedans. Le service comptes appelle le service client avec OpenFeign pour ajouter le nom et l'email du client à chaque compte.

![Comptes enrichis par OpenFeign](docs/screenshots/04-feign-enriched.png)

*Comptes enrichis par OpenFeign.*

**Capture 5, Circuit Breaker, réponse de secours.** C'est le test du Circuit Breaker. Quand le service client est arrêté, le service comptes répond quand même avec un client Not Available, au lieu de planter. C'est Resilience4j.

![Circuit Breaker, réponse de secours](docs/screenshots/05-circuit-breaker-fallback.png)

*Circuit Breaker, réponse de secours.*

**Capture 6, La gateway, porte d'entrée unique.** C'est le test de la gateway, port 8888. Tous les appels passent par elle, elle envoie chaque requête vers le bon service grâce à Eureka.

![La gateway, porte d'entrée unique](docs/screenshots/06-gateway-routes.png)

*La gateway, porte d'entrée unique.*

**Capture 7, Les outils MCP du bot.** C'est la liste des outils MCP que le bot IA peut utiliser : lister les clients, lister les comptes, chercher un compte. MCP permet à l'IA d'appeler les vrais services.

![Les outils MCP du bot](docs/screenshots/07-mcp-tools.png)

*Les outils MCP du bot.*

**Capture 8, Le chat IA répond avec les vraies données.** C'est la réponse du chat IA. La question est en français simple, et la réponse utilise les vrais comptes de la base, grâce aux outils MCP.

![Le chat IA répond avec les vraies données](docs/screenshots/08-chat-response.png)

*Le chat IA répond avec les vraies données.*

**Capture 9, Le bot Telegram répond.** C'est le bot Telegram E-Bank TP Bot. On lui pose une question sur les clients et les comptes, il répond avec les vraies données du projet.

![Le bot Telegram répond](docs/screenshots/09-telegram-reply.png)

*Le bot Telegram répond.*

**Capture 10, Le bot Discord répond.** C'est le bot Discord dans le salon ebank-tp. Même principe que Telegram : question en français, réponse avec les vrais clients.

![Le bot Discord répond](docs/screenshots/10-discord-reply.png)

*Le bot Discord répond.*

**Capture 11, Eureka après la Suite V2.** C'est Eureka après l'ajout du service opérations. Les 5 services sont UP, donc allumés et enregistrés.

![Eureka après la Suite V2](docs/screenshots/11-eureka-5-services-up.png)

*Eureka après la Suite V2.*

**Capture 12, Keycloak, les utilisateurs du realm.** C'est la page des utilisateurs dans Keycloak, realm ebank-realm. On voit les comptes de test qui servent à obtenir les tokens JWT.

![Keycloak, les utilisateurs du realm](docs/screenshots/12-keycloak-realm-users.png)

*Keycloak, les utilisateurs du realm.*

**Capture 13, Swagger du service opérations.** C'est la documentation du service opérations, port 8086 : débit, crédit, virement et historique des opérations d'un compte.

![Swagger du service opérations](docs/screenshots/13-swagger-operation-service.png)

*Swagger du service opérations.*

**Capture 14, Sans token, accès refusé 401.** C'est le test de sécurité sans token. Le serveur répond 401 Unauthorized. Sans token Keycloak, on ne peut pas voir les comptes.

![Sans token, accès refusé 401](docs/screenshots/14-401-no-token.png)

*Sans token, accès refusé 401.*

**Capture 15, Récupérer un token JWT.** C'est la réponse de Keycloak quand on se connecte avec user1. Elle contient le token JWT qu'on envoie ensuite dans les requêtes.

![Récupérer un token JWT](docs/screenshots/15-token-user1.png)

*Récupérer un token JWT.*

**Capture 16, Avec token, les comptes s'affichent.** C'est le même appel qu'avant, mais avec le token. Cette fois le serveur répond 200 et donne les 15 comptes enrichis avec les clients.

![Avec token, les comptes s'affichent](docs/screenshots/16-accounts-with-token.png)

*Avec token, les comptes s'affichent.*

**Capture 17, Historique des opérations.** C'est l'historique d'un compte après un débit, un crédit et un virement. Les 3 opérations sont enregistrées avec leur type et leur montant.

![Historique des opérations](docs/screenshots/17-operations-history.png)

*Historique des opérations.*

**Capture 18, Eureka, les 7 services de la V3.** C'est Eureka dans la version V3. Il y a maintenant 7 services UP, avec les nouveaux credit-service et analytics-service.

![Eureka, les 7 services de la V3](docs/screenshots/18-eureka-v3-services.png)

*Eureka, les 7 services de la V3.*

**Capture 19, Keycloak, les rôles CLIENT, AGENT, ADMIN.** C'est la page des rôles du realm. CLIENT crée une demande de crédit, AGENT approuve ou refuse, ADMIN administre. C'est la sécurité demandée dans la V3.

![Keycloak, les rôles CLIENT, AGENT, ADMIN](docs/screenshots/19-keycloak-roles-client-agent-admin.png)

*Keycloak, les rôles CLIENT, AGENT, ADMIN.*

**Capture 20, Swagger du service crédit.** C'est la documentation du service crédit, port 8087 : créer une demande, lister, approuver et refuser.

![Swagger du service crédit](docs/screenshots/20-swagger-credit-service.png)

*Swagger du service crédit.*

**Capture 21, Demande de crédit créée, en attente.** C'est une demande de crédit créée par client1 : 50000 sur 24 mois à 5.5 pour cent. Le statut est PENDING, en attente, et la mensualité calculée est 2204.78.

![Demande de crédit créée, en attente](docs/screenshots/21-credit-created-pending.png)

*Demande de crédit créée, en attente.*

**Capture 22, Demande approuvée par l'agent.** C'est la même demande après approbation par agent1. Le statut devient APPROVED. Un client ne peut pas approuver lui-même, il reçoit 403.

![Demande approuvée par l'agent](docs/screenshots/22-credit-approved-agent.png)

*Demande approuvée par l'agent.*

**Capture 23, Rapport Spring Batch en CSV.** C'est le rapport produit par le job Spring Batch : nombre de demandes, statuts, montant total et taux d'acceptation, en format CSV.

![Rapport Spring Batch en CSV](docs/screenshots/23-batch-report.png)

*Rapport Spring Batch en CSV.*

**Capture 24, Analytics, les événements Kafka comptés.** C'est le résumé du service analytics. Il a consommé les événements Kafka CREDIT_CREATED et CREDIT_APPROVED et il les compte par type, statut et jour.

![Analytics, les événements Kafka comptés](docs/screenshots/24-analytics-summary.png)

*Analytics, les événements Kafka comptés.*

**Capture 25, Prometheus surveille les services.** C'est la page des cibles Prometheus. Chaque service expose ses métriques Actuator, et Prometheus les récupère toutes les 15 secondes. Toutes les cibles sont UP.

![Prometheus surveille les services](docs/screenshots/25-prometheus-targets.png)

*Prometheus surveille les services.*

**Capture 26, Grafana, les graphiques du projet.** C'est le dashboard Grafana E-Bank : requêtes par seconde, erreurs, mémoire JVM et latence. Il lit les données de Prometheus.

![Grafana, les graphiques du projet](docs/screenshots/26-grafana-dashboard.png)

*Grafana, les graphiques du projet.*

**Capture 27, Le chat IA après réparation des clés.** C'est le test final du bot, le 28 décembre 2026, avec les nouvelles clés. Question : combien de comptes a le client 1. Réponse : 5 comptes, 4 épargne et 1 courant, avec les vraies données via MCP.

![Le chat IA après réparation des clés](docs/screenshots/27-bot-chat-mcp.png)

*Le chat IA après réparation des clés.*

