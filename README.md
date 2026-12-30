# notes-app

Application web de prise de notes pour organiser ses tâches du quotidien (sport, visite d'un lieu, courses…). L'utilisateur crée un compte, se connecte, puis crée, consulte, modifie et supprime ses notes, qu'il peut classer par catégories et suivre par statut (brouillon, en cours, terminée, archivée).

Le projet met en pratique le développement full-stack : une API REST sécurisée en **Spring Boot**, un client **Angular**, une base **PostgreSQL**, et une approche **contract-first** (le contrat OpenAPI est écrit avant le code).

> Projet réalisé dans le cadre du bootcamp Ynov — M2 Développement front / back.

**Documentation de l'API en ligne (sans rien installer)** : <https://buzz30gotcho.github.io/notes-app/>

**Accès rapide (en local, une fois lancé)** : avec Docker <http://localhost:8088> · en mode dev <http://localhost:4200> · documentation de l'API (Swagger UI) <http://localhost:8087/api/docs> · contrat brut <http://localhost:8087/api/openapi.yaml>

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
| Connexion (JWT dans un cookie `HttpOnly`), connexion directe après inscription | ✅ | ✅ |
| Profil de l'utilisateur connecté et déconnexion | ✅ | ✅ |
| Catégories (liste, création avec couleur, modification, suppression) | ✅ | ✅ |
| Notes : création (statut au choix, « En cours » par défaut), liste, filtres (statut, catégorie, dates), suppression | ✅ | ✅ |
| Notes : marquer comme terminée | ✅ | ✅ |
| Notes : consultation détaillée et modification complète | ✅ | ✅ |
| Notes : badge « En retard » (date passée et note en brouillon ou en cours) | — | ✅ |
| Profil : modification du nom affiché (l'e-mail n'est pas affiché) | ✅ | ✅ |

✅ fait · ⏳ à venir

---

## Stack technique

| Partie | Technologies |
| --- | --- |
| **API** (`api/`) | Java 17, Spring Boot 4, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security, Bean Validation, jjwt (JWT), BCrypt |
| **Base de données** | PostgreSQL 16 (Docker) ; H2 en mémoire pour les tests |
| **Client** (`client/`) | Angular 22 (composants standalone, signals, formulaires réactifs), TypeScript, Vitest |
| **Contrat** (`contracts/`) | OpenAPI 3.0.3 |
| **Documentation** | Swagger UI (springdoc-openapi) servant le contrat, Redocly CLI (validation du contrat) |
| **Qualité** | Back : Spotless (formatage), Checkstyle (lint), JaCoCo (couverture). Front : Prettier, ESLint (angular-eslint), couverture Vitest (v8) |
| **Outillage** | Maven Wrapper, npm, Docker Compose, GitHub Actions |

---

## Architecture

```text
notes-app/
├── api/                  # Back : API REST Spring Boot (+ Dockerfile)
│   └── src/main/java/com/example/notes/
│       ├── auth/         # Inscription, connexion, déconnexion, JWT + cookie, utilisateur
│       ├── category/     # Catégories de l'utilisateur
│       ├── note/         # Notes (CRUD, filtres, statut)
│       ├── common/       # Gestion globale des erreurs -> réponses { "message": ... }
│       └── config/       # Sécurité (Spring Security, CSRF, CSP), CORS
├── client/               # Front : application Angular (+ Dockerfile, nginx.conf, proxy.conf.json)
│   ├── e2e/              # Tests end-to-end Playwright (parcours complets dans un vrai navigateur)
│   └── src/app/
│       ├── auth/         # Pages login / register / profile, service, interceptor, guard
│       ├── categories/   # Liste, création, modification et suppression des catégories
│       └── notes/        # Liste, création, filtres et suppression des notes
├── contracts/
│   └── openapi.yaml      # Contrat de l'API : source de vérité pour le back ET le front
├── docker-compose.yml    # Toute l'application : db (PostgreSQL) + api (Spring) + web (Nginx)
├── .dockerignore         # Fichiers jamais envoyés à Docker (.env, node_modules, target…)
├── redocly.yaml          # Règles de validation du contrat OpenAPI
└── .github/workflows/    # CI du back, du front et du contrat
```

### Approche contract-first

Le fichier [`contracts/openapi.yaml`](contracts/openapi.yaml) décrit chaque route, ses données et ses codes de réponse **avant** l'implémentation. Le back et le front s'y conforment :

- les DTO Java (`RegisterRequest`, `AuthResponse`…) et les interfaces TypeScript (`auth.models.ts`) reprennent les schémas du contrat ;
- les tests vérifient les codes de réponse décrits (201, 400, 401, 409…).

### Parcours d'une requête authentifiée

```text
Angular                                   API Spring Boot
──────────────────────────────            ─────────────────────────────────────────────
Composant (ex. NoteList)
  → NotesService.create()
  → authInterceptor                 ──►   CsrfFilter
     withCredentials: true                  POST : header X-XSRF-TOKEN = cookie XSRF-TOKEN ? (sinon 403)
     (le navigateur joint les cookies     JwtAuthenticationFilter
      access_token et XSRF-TOKEN)           lit le cookie access_token, vérifie signature et expiration
     + header X-XSRF-TOKEN                → Spring Security : route publique ou protégée ? (sinon 401)
                                          → NoteController → NoteService → NoteRepository
  ◄── 201 { id, title, … }            ◄──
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

### 2. Tout lancer avec Docker (le plus simple)

```bash
docker compose up --build -d
```

Docker Compose construit et démarre les 3 services :

| Service | Rôle | Accessible depuis le PC |
|---|---|---|
| `db` | PostgreSQL | port 5433 (pour le mode dev) |
| `api` | API Spring Boot (`api/Dockerfile`) | **non** : seulement via Nginx |
| `web` | Nginx : sert le front compilé et transmet `/api/...` à l'API (`client/nginx.conf`) | **<http://localhost:8088>** |

Le navigateur ne parle qu'à Nginx : le front et l'API ont donc **la même origine** (pas de requête cross-origin). La documentation de l'API est sur <http://localhost:8088/api/docs>.

```bash
docker compose ps          # état des services
docker compose logs api    # messages de l'API
docker compose down        # arrête tout (les données restent dans le volume notes-pgdata)
```

Les étapes suivantes (3 à 5) servent à développer **sans** Docker pour l'API et le front, avec le rechargement automatique.

### 3. Mode dev : lancer seulement la base

```bash
docker compose up -d db
```

PostgreSQL écoute sur le port **5433** de la machine (pour éviter un conflit avec un Postgres local sur 5432). Les tables sont créées automatiquement par Hibernate au démarrage de l'API.

### 4. Mode dev : lancer l'API

```bash
cd api
./mvnw spring-boot:run
```

L'API est disponible sur **<http://localhost:8087/api>** :

- documentation interactive (Swagger UI) : **<http://localhost:8087/api/docs>** ;
- test rapide : <http://localhost:8087/api/hello>.

> Ouvrir directement `http://localhost:8087/api` (ou une route protégée comme `/api/notes`) renvoie `{"message":"Authentification requise"}` : c'est normal, ces routes demandent d'être connecté. Pour explorer l'API, passer par `/api/docs`.

### 5. Mode dev : lancer le client

```bash
cd client
npm install
npm start
```

L'application est disponible sur **<http://localhost:4200>**. Le front appelle `/api/...` (même origine) : le serveur de dev d'Angular transmet ces appels à `http://localhost:8087` grâce à `client/proxy.conf.json`, comme Nginx le fait dans Docker. Pages : `/register`, `/login`, et les pages protégées `/notes` (accueil), `/notes/:id` (détail et modification d'une note), `/categories`, `/profile`.

> L'ordre compte : **base → API → client**. Sans base, l'API ne démarre pas ; sans API, le client affiche « Impossible de joindre le serveur ».

### Arrêter

```bash
docker compose stop      # arrête les conteneurs (les données sont conservées dans le volume notes-pgdata)
```

---

## Variables d'environnement

| Variable | Rôle | Valeur par défaut |
| --- | --- | --- |
| `DB_USERNAME` | Utilisateur PostgreSQL (utilisé par Docker Compose **et** par l'API) | `notes` |
| `DB_PASSWORD` | Mot de passe PostgreSQL | `notes` |
| `JWT_SECRET` | Clé secrète de signature des jetons JWT (≥ 32 caractères) | aucune valeur utilisable : à définir |
| `AUTH_COOKIE_SECURE` | Attribut `Secure` du cookie JWT (envoyé uniquement en HTTPS). À ne passer à `false` que pour un test en HTTP hors `localhost` | `true` |

Fonctionnement :

- **Docker Compose** lit automatiquement le `.env` de la racine (`${DB_USERNAME:-notes}`).
- **Spring Boot** l'importe via `spring.config.import=optional:file:../.env[.properties]` dans `application.properties`, puis utilise `${DB_USERNAME:notes}`, `${JWT_SECRET:…}`.
- Aucun secret n'est versionné : `application.properties` ne contient que des valeurs par défaut de développement.

---

## Tests

### Tests de l'API

```bash
cd api
./mvnw test                 # tests
./mvnw verify               # tests + couverture JaCoCo (rapport : target/site/jacoco/index.html, seuil 80 % lignes / 70 % branches)
./mvnw spotless:apply       # formate le code Java (palantir-java-format)
./mvnw spotless:check       # vérifie le formatage sans rien modifier (utilisé par la CI)
./mvnw checkstyle:check     # lint : imports inutilisés, blocs vides, nommage, equals/hashCode… (règles : api/checkstyle.xml)
```

Les tests d'intégration démarrent l'application complète avec **MockMvc** et une base **H2 en mémoire** (configuration dans `api/src/test/resources/application.properties`) : aucune donnée n'est écrite dans PostgreSQL, et Docker n'est pas nécessaire.

| Fichier | Ce qui est testé |
| --- | --- |
| `AuthControllerTest` | `POST /auth/register` (201, 400, 409), `POST /auth/login` (200, 400, 401), `POST /auth/logout` ; attributs du cookie (`HttpOnly`, `Secure`, `SameSite=Lax`), aucun jeton dans le JSON ; CSRF : 403 sans jeton ou avec un mauvais jeton, 201 avec le bon |
| `UserControllerTest` | `GET /users/me` : 200 avec un cookie valide, 401 sans cookie, avec un jeton invalide ou falsifié ; `PATCH /users/me` : modification et retrait du nom affiché, 400 si trop long, 403 sans CSRF |
| `CategoryControllerTest` | `GET` / `POST` / `PUT` / `DELETE /categories` : création, modification, suppression (les notes restent, sans catégorie), validation, CSRF, isolation entre utilisateurs |
| `NoteControllerTest` | CRUD `/notes`, filtres, statut par défaut, 404 sur la note d'un autre utilisateur |
| `security/CsrfProtectionTest` | **CSRF** sur chaque route qui modifie des données : 403 sans jeton, avec un faux jeton, avec le cookie seul (attaque réelle) ou le header seul ; la donnée n'est **pas modifiée** après un refus ; succès avec le bon jeton ; les `GET` n'en demandent pas |
| `security/XssProtectionTest` | **XSS** : un `<script>` est stocké et renvoyé tel quel en JSON (jamais en HTML), avec `nosniff` et une CSP stricte ; couleur de catégorie piégée refusée (400) ; JWT illisible en JS (`HttpOnly`) |
| `docs/ApiDocumentationTest` | Swagger UI et contrat accessibles sans connexion, Swagger UI pointe vers le contrat, CSP de la doc et CSP stricte de l'API conservée |
| `SecurityHeadersTest` | En-têtes de sécurité (CSP, `X-Frame-Options`, `X-Content-Type-Options`) et CORS (dont `Allow-Credentials`) |

### Tests du client

```bash
cd client
npm test                    # tous les tests (mode watch)
npm run test:unit           # tests unitaires : les services (*.service.spec.ts) et les règles métier (*.models.spec.ts, ex. « En retard »)
npm run test:integration    # tests d'intégration : composants + template + service, serveur HTTP simulé
npm run test:coverage       # tous les tests + couverture (rapport : coverage/notes-front/index.html, seuil 80 % lignes / 70 % branches)
npm run build               # build de production
npm run lint                # ESLint : bugs probables, bonnes pratiques Angular, accessibilité des templates
npm run format              # Prettier : formate tout le code
npm run format:check        # Prettier : vérifie le formatage sans rien modifier (utilisé par la CI)
```

Les appels HTTP sont simulés avec `HttpTestingController` : aucun back n'est nécessaire pour lancer les tests.

### Tests end-to-end (Playwright)

Un vrai navigateur (Chromium) clique dans l'application **complète** (front Nginx + API + PostgreSQL), comme un utilisateur. Les tests sont dans [`client/e2e/`](client/e2e) :

| Fichier | Parcours testés |
| --- | --- |
| [`auth.e2e.ts`](client/e2e/auth.e2e.ts) | Page d'accueil, page protégée → `/login`, inscription → déconnexion → reconnexion, mauvais mot de passe, e-mail déjà utilisé |
| [`notes.e2e.ts`](client/e2e/notes.e2e.ts) | Créer une note avec statut, la cocher « Terminée », l'ouvrir et la modifier, la supprimer, filtrer par statut, badge « En retard » |
| [`categories-profile.e2e.ts`](client/e2e/categories-profile.e2e.ts) | Créer une catégorie et la donner à une note, modifier son nom affiché |

```bash
docker compose up -d --build     # 1. lancer toute l'appli (http://localhost:8088)
cd client
npx playwright install chromium  # 2. une seule fois : télécharger le navigateur
npm run e2e                      # 3. lancer les tests E2E
npm run e2e:report               # rapport HTML (traces et captures des tests en échec)
```

Chaque test crée son **propre compte** (e-mail unique) : les tests sont indépendants et peuvent tourner en parallèle. Une autre adresse peut être testée avec `E2E_BASE_URL=https://… npm run e2e`.

Tests de sécurité du client : [`src/app/security/xss.spec.ts`](client/src/app/security/xss.spec.ts). Des notes, catégories et noms d'utilisateur piégés (`<script>`, `<img onerror>`, `<svg onload>`, liens `javascript:`, `<iframe>`) doivent s'afficher **comme du texte** : aucune balise créée, aucun code exécuté. Ces tests échouent bien si l'on introduit une faille (essai fait avec `[innerHTML]`). Le jeton CSRF côté client est testé dans `auth.interceptor.spec.ts` (header `X-XSRF-TOKEN` sur `POST`/`PATCH`/`DELETE`, jamais envoyé à un autre site).

---

## API

URL de base : `http://localhost:8087/api`. Toutes les erreurs suivent le format `{ "message": "..." }`.

| Méthode | Route | Description | Auth | État |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/register` | Créer un compte (pose le cookie : connecté directement) | — | ✅ |
| `POST` | `/auth/login` | Se connecter (pose le cookie `access_token`) | — | ✅ |
| `POST` | `/auth/logout` | Se déconnecter (supprime le cookie) | CSRF | ✅ |
| `GET` | `/users/me` | Profil de l'utilisateur connecté | Cookie | ✅ |
| `PATCH` | `/users/me` | Modifier son nom affiché (`null` pour le retirer) | Cookie + CSRF | ✅ |
| `GET` | `/categories` | Lister ses catégories | Cookie | ✅ |
| `POST` | `/categories` | Créer une catégorie | Cookie + CSRF | ✅ |
| `PUT` | `/categories/{id}` | Renommer une catégorie ou changer sa couleur | Cookie + CSRF | ✅ |
| `DELETE` | `/categories/{id}` | Supprimer une catégorie (ses notes restent, sans catégorie) | Cookie + CSRF | ✅ |
| `GET` | `/notes` | Lister et filtrer ses notes | Cookie | ✅ |
| `POST` | `/notes` | Créer une note | Cookie + CSRF | ✅ |
| `GET` | `/notes/{noteId}` | Consulter une note | Cookie | ✅ |
| `PATCH` | `/notes/{noteId}` | Modifier une note (statut, date, catégorie…) | Cookie + CSRF | ✅ |
| `DELETE` | `/notes/{noteId}` | Supprimer une note | Cookie + CSRF | ✅ |

**Cookie** : le cookie `access_token` (JWT) est envoyé automatiquement par le navigateur. **CSRF** : le header `X-XSRF-TOKEN` doit contenir la valeur du cookie `XSRF-TOKEN`, sinon **403**.

### Documentation interactive (Swagger UI)

Deux façons de consulter la documentation, toutes deux générées depuis le même contrat :

| | URL | Try it out |
| --- | --- | --- |
| **En ligne, en permanence** (GitHub Pages) | <https://buzz30gotcho.github.io/notes-app/> | non (pas d'API derrière la page) |
| **Avec l'API lancée en local** | <http://localhost:8087/api/docs> | oui |

La version en ligne est republiée automatiquement par le workflow [`docs.yml`](.github/workflows/docs.yml) à chaque modification du contrat sur `main` (après validation par Redocly).

Avec l'API lancée en local : **<http://localhost:8087/api/docs>**

- Affiche **le contrat lui-même** ([`contracts/openapi.yaml`](contracts/openapi.yaml), copié dans l'API à la compilation et servi sur `/api/openapi.yaml`) : la documentation ne peut pas diverger du contrat (approche contract-first).
- Bouton **Try it out** pour tester les routes depuis le navigateur : appeler d'abord `POST /auth/login` (le cookie est posé), puis les autres routes. Swagger UI recopie automatiquement le cookie `XSRF-TOKEN` dans le header `X-XSRF-TOKEN`.
- Pages publiques avec leur propre CSP (uniquement nos scripts et styles) ; la CSP stricte des routes de l'API reste inchangée (testé dans `ApiDocumentationTest`).

### Exemple

```bash
# Connexion : les cookies (access_token + XSRF-TOKEN) sont enregistrés dans cookies.txt
curl -c cookies.txt -X POST http://localhost:8087/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"camille@example.com","password":"motdepasse123"}'
# Réponse : { "user": { ... } } (le JWT n'est PAS dans le JSON, il est dans le cookie)

# Lecture : il suffit de renvoyer les cookies
curl -b cookies.txt http://localhost:8087/api/users/me

# Écriture : il faut AUSSI recopier le jeton CSRF dans le header
XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' cookies.txt)
curl -b cookies.txt -X POST http://localhost:8087/api/categories \
  -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $XSRF" \
  -d '{"name":"Sport","color":"#22C55E"}'
```

---

## Sécurité

| Sujet | Mise en œuvre |
| --- | --- |
| **Mots de passe** | Jamais stockés en clair : hachés avec **BCrypt**. |
| **Authentification** | Jeton **JWT** signé (HMAC-SHA) avec `JWT_SECRET`, valable 60 minutes, transporté dans un **cookie** `access_token` : `HttpOnly` (illisible en JavaScript), `Secure` (HTTPS uniquement, `localhost` toléré), `SameSite=Lax`, `Max-Age` = durée du JWT. Il n'apparaît jamais dans le JSON ni dans le `localStorage`. |
| **Contrôle d'accès** | Spring Security : seules `/auth/**`, `/hello` et la documentation (`/docs`, `/openapi.yaml`) sont publiques. `JwtAuthenticationFilter` lit le cookie et vérifie le jeton à chaque requête ; sinon **401** au format du contrat. API **sans session** (stateless). Chaque utilisateur n'accède qu'à ses propres catégories et notes (404 sinon). |
| **Déconnexion** | `POST /auth/logout` : l'API demande au navigateur de supprimer le cookie (`Max-Age=0`), le JavaScript ne pouvant pas effacer un cookie `HttpOnly`. |
| **CSRF** | Le navigateur joint les cookies automatiquement, même aux requêtes déclenchées par un autre site. Protection par **double submit cookie** : l'API pose un cookie `XSRF-TOKEN` lisible en JS, le front le recopie dans le header `X-XSRF-TOKEN` pour chaque `POST`/`PATCH`/`DELETE`. Un autre site ne peut pas lire ce cookie (SOP), donc pas fabriquer le header : **403**. `SameSite=Lax` ajoute une deuxième barrière. Seules l'inscription et la connexion en sont exemptées (pas encore de session à détourner). |
| **XSS** | 1) Le JWT est en `HttpOnly` : un script injecté ne peut pas le voler. 2) Angular échappe tout texte affiché avec `{{ }}`. 3) La **CSP** du client (`script-src 'self'`) bloque tout script inline ou externe. 4) L'interceptor n'envoie cookies et jeton CSRF **qu'à notre API** (`withCredentials` uniquement pour `API_BASE_URL`). |
| **CORS / SOP** | Le front appelle `/api` sur **sa propre origine** (proxy Nginx dans Docker, proxy Angular en dev) : pas de requête cross-origin. Le CORS reste configuré en filet de sécurité : seule l'origine `http://localhost:4200` est autorisée, avec `Access-Control-Allow-Credentials: true` ; les autres origines sont refusées (testé). |
| **CSP** | API : `default-src 'none'; frame-ancestors 'none'` (elle ne renvoie que du JSON). Documentation Swagger UI : CSP dédiée qui n'autorise que nos propres scripts, styles et images (aucun script externe ou inline, pas d'iframe). Client : balise `<meta>` dans `index.html` qui limite scripts, styles, images et requêtes aux sources autorisées. |
| **Messages d'erreur** | Même réponse 401 pour un e-mail inconnu et un mauvais mot de passe : on ne révèle pas quels e-mails ont un compte. |
| **Secrets** | Dans `.env`, ignoré par Git. Jamais dans le code ni dans `application.properties`. |
| **Côté front** | Le `authGuard` redirige vers `/login` si aucune session n'est active (vérifiée via `GET /users/me` après un rechargement, le cookie étant illisible en JS). C'est un confort d'interface : la vraie protection des données reste le back. |

> **Pourquoi un cookie plutôt que le `localStorage` ?** Un jeton dans le `localStorage` est lisible par n'importe quel script : une faille XSS suffit à le voler et à l'utiliser depuis une autre machine. Le cookie `HttpOnly` supprime ce risque, au prix d'une protection CSRF, mise en place ci-dessus.
>
> **En production**, le front et l'API doivent être sur le **même site** (idéalement la même origine derrière un reverse proxy) et servis en **HTTPS**, sinon les cookies `Secure` / `SameSite=Lax` ne sont pas envoyés.

---

## Intégration continue

GitHub Actions lance les vérifications sur chaque **Pull Request** et après chaque **merge sur `main`**, uniquement pour la partie modifiée :

| Workflow | Déclenché si la PR / le merge modifie | Jobs |
| --- | --- | --- |
| [`ci-api.yml`](.github/workflows/ci-api.yml) | `api/`, `contracts/`, `shared/` | Tests et couverture JaCoCo (JDK 17), lint (Checkstyle) et formatage (Spotless) |
| [`ci-client.yml`](.github/workflows/ci-client.yml) | `client/`, `contracts/`, `shared/` | Tests unitaires, tests d'intégration, couverture, lint et formatage, build, en parallèle |
| [`ci-e2e.yml`](.github/workflows/ci-e2e.yml) | `api/`, `client/`, `contracts/`, `docker-compose.yml` | Lance toute l'appli avec Docker Compose puis les tests E2E Playwright (rapport téléchargeable en cas d'échec) |
| [`ci-contract.yml`](.github/workflows/ci-contract.yml) | `contracts/`, `redocly.yaml` | Validation du contrat OpenAPI avec Redocly CLI (règles dans [`redocly.yaml`](redocly.yaml)) |
| [`docs.yml`](.github/workflows/docs.yml) | `contracts/` (sur `main` uniquement) | Publication de la documentation Swagger UI sur GitHub Pages |

La couverture est affichée dans le résumé de chaque exécution de la CI, et le rapport HTML complet est téléchargeable (onglet **Artifacts** : `coverage-api`, `coverage-client`). La CI échoue si la couverture passe sous **80 % des lignes** ou **70 % des branches**.

| Couverture actuelle | Lignes | Branches |
| --- | --- | --- |
| API (JaCoCo) | 94 % | 85 % |
| Client (Vitest) | 94 % | 84 % |

Bonnes pratiques appliquées : droits minimum (`permissions: contents: read`) et annulation automatique d'une CI de PR devenue obsolète après un nouveau push (`concurrency`).

---

## Workflow Git

- `main` est la branche stable : on n'y pousse jamais directement.
- Chaque évolution se fait sur une branche dédiée (`feature/…`, `chore/…`), puis passe par une **Pull Request** dont la CI doit être verte avant le merge (GitHub Flow).
- Les messages de commit suivent **Conventional Commits** : `feat(api): …`, `test(client): …`, `ci: …`, `style: …`.

---

## Feuille de route

- [x] Inscription, connexion, JWT, profil (back + front)
- [x] Sécurité : Spring Security, CORS, CSP, JWT en cookie `HttpOnly`, protection CSRF, XSS
- [x] Tests d'intégration back et front, CI GitHub Actions
- [x] Catégories et notes côté API et côté front
- [x] Notes côté front : page de détail et modification complète
- [x] Amélioration de l'interface (design commun beige / marron, pages responsives)
- [x] Modification du profil, statut choisi à la création d'une note, badge « En retard »
- [x] Tests end-to-end (Playwright, lancés aussi par la CI)
- [x] Qualité de code : lint, formatage, couverture de tests (back et front, vérifiés par la CI)
- [x] Documentation de l'API (Swagger UI sur `/api/docs`, à partir du contrat)
- [x] Conteneurisation complète (API + client + base) avec Docker Compose
- [ ] `AGENTS.md`
- [ ] Déploiement en ligne (URLs de production dans la CSP et le CORS)
