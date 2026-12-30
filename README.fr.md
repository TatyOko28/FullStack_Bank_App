# Digital Bank

Banque en ligne : comptes, virements, prêts, cartes, détection de fraude et notifications en temps réel.
Java 21, Spring Boot 4.1, Angular 22, PostgreSQL, Redis.

## Démarrer avec IntelliJ IDEA Community

Prérequis : JDK 21, Node.js 24 LTS (24.15 ou plus) et **Docker Desktop démarré**.

1. *File > Open*, choisissez le dossier `digital-banking`, puis attendez la fin de l'import Maven.
2. Si IntelliJ le propose, acceptez *Enable annotation processing* (Lombok).
3. Construisez l'interface une première fois, dans un terminal : `cd frontend`, puis `npm ci`, puis `npm run build`.
4. En haut à droite, choisissez **1 - Banque (Docker)** et cliquez sur ▶.

L'application lance elle-même PostgreSQL, Redis, pgAdmin et Mailpit, puis Flyway crée les tables.

Pour modifier l'interface : laissez l'application tourner, lancez `npm start` dans `frontend/` et ouvrez http://localhost:4200.
La page se recharge à chaque modification.

| Adresse | Contenu |
|---|---|
| http://localhost:8080 | Espace client et administration |
| http://localhost:8080/swagger-ui.html | Swagger |
| http://localhost:5050 | pgAdmin |
| http://localhost:8025 | E-mails envoyés (Mailpit) |

Comptes de démonstration, mot de passe `Password123!` pour tous :

| E-mail | Rôle |
|---|---|
| `alice@bank.local`, `bob@bank.local` | Clients |
| `conseiller@bank.local` | Conseiller : identités, guichet, prêts, fraude |
| `admin@bank.local` | Administrateur : tout, plus comptabilité, utilisateurs et audit |

### pgAdmin

Ouvrez http://localhost:5050, puis *Servers > Digital Bank*. Mot de passe : `bank` (cochez *Save password*).
Les tables sont dans *Databases > bank > Schemas > public > Tables*.

Avec un pgAdmin déjà installé sur votre machine : hôte `localhost`, port **5433**, base, utilisateur et mot de passe `bank`.

### Vous avez déjà PostgreSQL sur votre machine ?

Dans pgAdmin, *Query Tool* sur la base `postgres`, exécutez ces deux lignes **l'une après l'autre** :

```sql
CREATE USER bank WITH PASSWORD 'bank';
CREATE DATABASE bank OWNER bank;
```

Puis lancez `docker compose up -d redis mailpit` et démarrez avec **2 - Banque (PostgreSQL local)**.

### En cas de problème

| Symptôme | Solution |
|---|---|
| `Unable to start docker compose` | Démarrez Docker Desktop |
| `port is already allocated` | Changez le port de gauche dans `compose.yaml` (par ex. `127.0.0.1:5434:5432`) |
| `cannot find symbol getXxx()` | *Settings > Build > Compiler > Annotation Processors > Enable*, puis *Build > Rebuild Project* |
| `Migration checksum mismatch` | Une migration déjà jouée a été modifiée. En dev : `docker compose down -v` (**efface les données**) |

## Reprendre votre projet start.spring.io

Le plus simple est d'ouvrir ce dossier. Pour garder le vôtre, remplacez son `pom.xml` et son dossier `src`, puis copiez
`compose.yaml`, `docker/` et `.run/`. Conservez vos fichiers `mvnw`, `mvnw.cmd` et `.mvn`.
Le paquet Java est `com.digitalbank` ; pour en changer, *Refactor > Rename* sur le paquet.

## Tests

| Commande | Contenu |
|---|---|
| `npm test` (dans `frontend/`) | Tests unitaires Angular (Vitest) |
| `mvn test` | Tests unitaires (JUnit 5, Mockito) |
| `mvn verify` | + intégration : Testcontainers, REST Assured, WireMock (Docker requis) |
| `mvn verify -Pe2e` | Tests navigateur (Playwright, interface déjà construite) à la place des tests d'intégration |

Sans Maven installé : panneau *Maven* d'IntelliJ, *Lifecycle > verify*.

**Postman** : importez `docs/postman_collection.json`, puis exécutez les requêtes dans l'ordre ; jetons et identifiants sont enregistrés tout seuls.
**Swagger** : appelez `/auth/login`, copiez `accessToken`, cliquez sur *Authorize*.

## Organisation du code

Chaque module suit le même ordre : migration, `enums`, `entity`, `repository`, `dto`, `mapper`, `exception`,
`validator`, `service`, `controller`, puis tests.

| Module | Migration | Rôle |
|---|---|---|
| `common`, `event`, `audit` | V1 | Idempotence, outbox, journal d'audit |
| `auth` | V2 | Inscription, JWT, rotation des jetons, rôles |
| `customer` | V3 | Profil et vérification d'identité (KYC) |
| `account` | V4 | Comptes, IBAN, gel, clôture |
| `ledger` | V5 | Comptabilité en partie double, rapprochement |
| `transaction` | V6 | Dépôts, retraits, virements |
| `fraud` | V7 | Règles, score externe, revue manuelle |
| `loan` | V8 | Simulation, octroi, échéancier, prélèvement |
| `card` | V9 | Cartes, plafonds, paiements |
| `notification` | V10 | Notifications, WebSocket, e-mails |
| `dashboard` | - | Indicateurs d'administration |

## Choix importants

- **Partie double.** Chaque mouvement écrit un débit et un crédit égaux. PostgreSQL le revérifie au COMMIT et interdit de modifier le journal.
- **Idempotence.** Les opérations d'argent exigent un en-tête `Idempotency-Key`. Même clé et même requête : même résultat, un seul débit.
- **Concurrence.** Les comptes sont verrouillés (`SELECT ... FOR UPDATE`) dans un ordre fixe, ce qui évite double dépense et interblocage.
- **Événements.** Ils sont écrits en base dans la transaction (outbox), puis publiés dans Redis Streams. Les consommateurs dédupliquent, réessayent et isolent les messages en échec.
- **Architecture.** Une seule application découpée en modules, et non des microservices : un virement reste une transaction unique. Elle peut tourner sur plusieurs instances.
- **Fraude.** Score de 0 à 100 : à partir de 50 le virement est suspendu et les fonds réservés ; à partir de 90 il est refusé. Seuils dans `application.yaml`.
- **Cartes.** Ni le numéro complet ni le cryptogramme ne sont stockés ; ils s'affichent une seule fois.

## Monitoring

```bash
docker compose -f compose.observability.yaml up -d
```

Démarrez avec **3 - Banque + monitoring**. Grafana : http://localhost:3000 (tableau *Digital Bank*, traces dans *Explore > Tempo*).
Prometheus : http://localhost:9090.

## Kubernetes sur votre PC

Deux instances de la banque, avec le chart Helm et le profil de production : suivez la section
[Kubernetes on your computer](README.md#kubernetes-on-your-computer) du README anglais. L'application est alors sur
http://localhost:8088, avec une base séparée et vide.

## Déploiement

Voir [docs/DEPLOIEMENT.md](docs/DEPLOIEMENT.md).

## Limites

Projet pédagogique, pas une banque agréée. Restent simulés ou absents : réseaux de paiement (SEPA, SWIFT, Visa),
contrôle réel des pièces d'identité, change entre devises, double authentification et réinitialisation du mot de passe
