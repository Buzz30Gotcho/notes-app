# ---------- Étape 1 : compiler Angular ----------
# Même version de Node que sur ta machine (v24)
FROM node:24-alpine AS build
WORKDIR /app

# D'abord SEULEMENT les fichiers de dépendances → Docker met "npm ci" en cache
# tant que package.json ne change pas (builds suivants beaucoup plus rapides)
COPY client/package.json client/package-lock.json ./
RUN npm ci

# Puis le reste du code, et on compile
COPY client/ ./
RUN npm run build

# ---------- Étape 2 : servir les fichiers avec Nginx ----------
FROM nginx:alpine

# Les fichiers compilés vont dans le dossier que Nginx sert par défaut
COPY --from=build /app/dist/notes-front/browser /usr/share/nginx/html

# Notre config : /api -> l'API, et les routes Angular -> index.html
COPY client/nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80