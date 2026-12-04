# notes-app

Application web de prise de notes pour organiser ses tâches du quotidien (sport, visite d'un lieu, courses…). L'utilisateur crée un compte, se connecte, puis crée, consulte, modifie et supprime ses notes, qu'il peut classer par catégories et suivre par statut (brouillon, en cours, terminée, archivée).

Le projet met en pratique le développement full-stack : une API REST sécurisée en **Spring Boot**, un client **Angular**, une base **PostgreSQL**, et une approche **contract-first** (le contrat OpenAPI est écrit avant le code).

> Projet réalisé dans le cadre du bootcamp Ynov — M2 Développement front / back.

---

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Stack technique](#stack-technique)
- [Architecture](#architecture)
- [Démarrage rapide](#démarrage-rapide)
- [Variables d'environnement](#variables-denvironnement)
- [Tests](#tests)
- [API](#api)
- [Sécurité](#sécurité)
- [Intégration continue](#intégration-continue)
- [Workflow Git](#workflow-git)
- [Feuille de route](#feuille-de-route)

---

## Fonctionnalités

| Fonctionnalité | Back | Front |
| --- | --- | --- |
| Inscription (nom affiché facultatif, e-mail, mot de passe) | ✅ | ✅ |
| Connexion avec jeton JWT | ✅ | ✅ |
| Profil de l'utilisateur connecté et déconnexion | ✅ | ✅ |
| Catégories (liste, création avec couleur) | ⏳ | ✅ |
| Notes (création, liste filtrée, consultation, modification, suppression) | ⏳ | ⏳ |

✅ fait · ⏳ à venir

---

## Stack technique

| Partie | Technologies |
| --- | --- |
| **API** (`api/`) | Java 17, Spring Boot 4, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security, Bean Validation, jjwt (JWT), BCrypt |
| **Base de données** | PostgreSQL 16 (Docker) ; H2 en mémoire pour les tests |
| **Client** (`client/`) | Angular 22 (composants standalone, signals, formulaires réactifs), TypeScript, Vitest |
| **Contrat** (`contracts/`) | OpenAPI 3.0.3 |
| **Outillage** | Maven Wrapper, npm, Docker Compose, GitHub Actions |

---

## Architecture

```text
notes-app/
├── api/                  # Back : API REST Spring Boot
│   └── src/main/java/com/example/notes/
│       ├── auth/         # Inscription, connexion, JWT, utilisateur (entité, repository, service, contrôleurs)
│       ├── common/       # Gestion globale des erreurs -> réponses { "message": ... }
│       └── config/       # Sécurité (Spring Security, CSP), CORS, beans partagés
├── client/               # Front : application Angular
│   └── src/app/
│       ├── auth/         # Pages login / register / profile, service, interceptor, guard
│       └── categories/   # Liste et création des catégories
├── contracts/
│   └── openapi.yaml      # Contrat de l'API : source de vérité pour le back ET le front
├── docker-compose.yml    # Base PostgreSQL
└── .github/workflows/    # CI du back et du front
```

### Approche contract-first

Le fichier [`contracts/openapi.yaml`](contracts/openapi.yaml) décrit chaque route, ses données et ses codes de réponse **avant** l'implémentation. Le back et le front s'y conforment :

- les DTO Java (`RegisterRequest`, `AuthResponse`…) et les interfaces TypeScript (`auth.models.ts`) reprennent les schémas du contrat ;
- les tests vérifient les codes de réponse décrits (201, 400, 401, 409…).

### Parcours d'une requête authentifiée

```text
Angular                                   API Spring Boot
──────────────────────────────            ─────────────────────────────────────────────
Composant (ex. Profile)
  → AuthService.me()
  → authInterceptor                 ──►   JwtAuthenticationFilter
     ajoute "Authorization: Bearer …"       vérifie la signature et l'expiration du JWT
                                            → Spring Security : route publique ou protégée ?
                                            → UserController → AuthService → UserRepository
  ◄── 200 { id, displayName, email }  ◄──   (ou 401 { "message": ... } si jeton absent/invalide)
```

---

## Démarrage rapide

### Prérequis

- **Java 17** ou plus récent
- **Node.js 22** ou plus récent (Angular 22 ne fonctionne pas avec les versions plus anciennes)
- **Docker** et Docker Compose

### 1. Configurer les variables d'environnement

Créer un fichier `.env` à la racine du projet (il est ignoré par Git) :

```properties
DB_USERNAME=notes
DB_PASSWORD=choisir-un-mot-de-passe
JWT_SECRET=une-chaine-aleatoire-d-au-moins-32-caracteres
```

> ⚠️ `JWT_SECRET` doit faire **au moins 32 caractères**, sinon la génération des jetons échoue. Exemple pour en générer un : `openssl rand -base64 48`.

### 2. Lancer la base de données

```bash
docker compose up -d
```

PostgreSQL écoute sur le port **5433** de la machine (pour éviter un conflit avec un Postgres local sur 5432). Les tables sont créées automatiquement par Hibernate au démarrage de l'API.

### 3. Lancer l'API

```bash
cd api
./mvnw spring-boot:run
```

L'API est disponible sur **<http://localhost:8087/api>** (test rapide : <http://localhost:8087/api/hello>).

### 4. Lancer le client

```bash
cd client
npm install
npm start
```

L'application est disponible sur **<http://localhost:4200>**. Pages disponibles : `/register`, `/login`, `/profile` (protégée), `/categories`.

### Arrêter

```bash
docker compose stop      # arrête la base (les données sont conservées dans le volume notes-pgdata)
```

---

## Variables d'environnement

| Variable | Rôle | Valeur par défaut |
| --- | --- | --- |
| `DB_USERNAME` | Utilisateur PostgreSQL (utilisé par Docker Compose **et** par l'API) | `notes` |
| `DB_PASSWORD` | Mot de passe PostgreSQL | `notes` |
| `JWT_SECRET` | Clé secrète de signature des jetons JWT (≥ 32 caractères) | aucune valeur utilisable : à définir |

Fonctionnement :

- **Docker Compose** lit automatiquement le `.env` de la racine (`${DB_USERNAME:-notes}`).
- **Spring Boot** l'importe via `spring.config.import=optional:file:../.env[.properties]` dans `application.properties`, puis utilise `${DB_USERNAME:notes}`, `${JWT_SECRET:…}`.
- Aucun secret n'est versionné : `application.properties` ne contient que des valeurs par défaut de développement.

---

## Tests

### Tests de l'API

```bash
cd api
./mvnw test
```

Les tests d'intégration démarrent l'application complète avec **MockMvc** et une base **H2 en mémoire** (configuration dans `api/src/test/resources/application.properties`) : aucune donnée n'est écrite dans PostgreSQL, et Docker n'est pas nécessaire.

| Fichier | Ce qui est testé |
| --- | --- |
| `AuthControllerTest` | `POST /auth/register` (201, 400, 409) et `POST /auth/login` (200, 400, 401) |
| `UserControllerTest` | `GET /users/me` : 200 avec un jeton valide, 401 sans jeton, avec un jeton invalide ou falsifié |
| `SecurityHeadersTest` | En-têtes de sécurité (CSP, `X-Frame-Options`, `X-Content-Type-Options`) et CORS |

### Tests du client

```bash
cd client
npm test                    # tous les tests (mode watch)
npm run test:unit           # tests unitaires : les services (*.service.spec.ts)
npm run test:integration    # tests d'intégration : composants + template + service, serveur HTTP simulé
npm run build               # build de production
```

Les appels HTTP sont simulés avec `HttpTestingController` : aucun back n'est nécessaire pour lancer les tests.

---

## API

URL de base : `http://localhost:8087/api`. Toutes les erreurs suivent le format `{ "message": "..." }`.

| Méthode | Route | Description | Auth | État |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/register` | Créer un compte | — | ✅ |
| `POST` | `/auth/login` | Se connecter | — | ✅ |
| `GET` | `/users/me` | Profil de l'utilisateur connecté | JWT | ✅ |
| `GET` | `/categories` | Lister ses catégories | JWT | ⏳ |
| `POST` | `/categories` | Créer une catégorie | JWT | ⏳ |
| `GET` | `/notes` | Lister et filtrer ses notes | JWT | ⏳ |
| `POST` | `/notes` | Créer une note | JWT | ⏳ |
| `GET` | `/notes/{noteId}` | Consulter une note | JWT | ⏳ |
| `PATCH` | `/notes/{noteId}` | Modifier une note (statut, date, catégorie…) | JWT | ⏳ |
| `DELETE` | `/notes/{noteId}` | Supprimer une note | JWT | ⏳ |

Le détail des données et des codes de réponse est dans [`contracts/openapi.yaml`](contracts/openapi.yaml).

### Exemple

```bash
# Connexion : récupère un jeton
curl -X POST http://localhost:8087/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"camille@example.com","password":"motdepasse123"}'

# Réponse : { "accessToken": "eyJ...", "tokenType": "Bearer", "user": { ... } }

# Profil : le jeton est envoyé dans l'en-tête Authorization
curl http://localhost:8087/api/users/me -H "Authorization: Bearer eyJ..."
```

---

## Sécurité

| Sujet | Mise en œuvre |
| --- | --- |
| **Mots de passe** | Jamais stockés en clair : hachés avec **BCrypt**. |
| **Authentification** | Jeton **JWT** signé (HMAC-SHA) avec `JWT_SECRET`, valable 60 minutes. Le client l'envoie dans l'en-tête `Authorization: Bearer …`. |
| **Contrôle d'accès** | Spring Security : seules `/auth/**` et `/hello` sont publiques. Un filtre (`JwtAuthenticationFilter`) vérifie le jeton à chaque requête ; sinon **401** au format du contrat. API **sans session** (stateless). |
| **Messages d'erreur** | Même réponse 401 pour un e-mail inconnu et un mauvais mot de passe : on ne révèle pas quels e-mails ont un compte. |
| **CORS / SOP** | Le navigateur bloque par défaut les appels entre origines différentes (Same-Origin Policy). L'API n'autorise que l'origine du front (`http://localhost:4200`) ; les autres origines sont refusées (testé). |
| **CSRF** | Protection désactivée **volontairement** : le jeton passe dans un en-tête que le navigateur n'ajoute jamais tout seul (contrairement à un cookie), donc une attaque CSRF ne peut pas l'utiliser. |
| **XSS** | 1) Angular échappe tout texte affiché avec `{{ }}`. 2) La **CSP** du client (`script-src 'self'`) bloque tout script inline ou externe, même injecté (vérifié dans un navigateur). 3) L'interceptor n'envoie le jeton **qu'à notre API**, jamais à un autre domaine. |
| **CSP** | API : `default-src 'none'; frame-ancestors 'none'` (elle ne renvoie que du JSON). Client : balise `<meta>` dans `index.html` qui limite scripts, styles, images et requêtes aux sources autorisées. |
| **Secrets** | Dans `.env`, ignoré par Git. Jamais dans le code ni dans `application.properties`. |
| **Côté front** | Le `authGuard` redirige vers `/login` si l'utilisateur n'est pas connecté. C'est un confort d'interface : la vraie protection des données reste le back. |

> Choix assumé : le jeton est stocké dans le `localStorage`. C'est simple et compatible avec une API séparée du front, mais lisible par du JavaScript : d'où l'importance des protections XSS ci-dessus. L'alternative (cookie `HttpOnly`) protège du vol par XSS mais impose une protection CSRF.

---

## Intégration continue

GitHub Actions lance les vérifications sur chaque **Pull Request**, uniquement pour la partie modifiée :

| Workflow | Déclenché si la PR modifie | Jobs |
| --- | --- | --- |
| [`ci-api.yml`](.github/workflows/ci-api.yml) | `api/`, `contracts/`, `shared/` | Tests Maven (JDK 17) |
| [`ci-client.yml`](.github/workflows/ci-client.yml) | `client/`, `contracts/`, `shared/` | Tests unitaires, tests d'intégration et build, en parallèle |

---

## Workflow Git

- `main` est la branche stable : on n'y pousse jamais directement.
- Chaque évolution se fait sur une branche dédiée (`feature/…`, `chore/…`), puis passe par une **Pull Request** dont la CI doit être verte avant le merge (GitHub Flow).
- Les messages de commit suivent **Conventional Commits** : `feat(api): …`, `test(client): …`, `ci: …`, `style: …`.

---

## Feuille de route

- [x] Inscription, connexion, JWT, profil (back + front)
- [x] Sécurité : Spring Security, CORS, CSP, justification CSRF / XSS
- [x] Tests d'intégration back et front, CI GitHub Actions
- [ ] Catégories et notes côté API, notes côté front
- [ ] Tests end-to-end
- [ ] Qualité de code : lint, formatage, couverture de tests
- [ ] Documentation de l'API en ligne (Swagger UI)
- [ ] Conteneurisation complète (API + client + base) avec Docker Compose
- [ ] `AGENTS.md`
- [ ] Déploiement en ligne (URLs de production dans la CSP et le CORS)
