# ---------- Étape 1 : compiler l'API ----------
# Image avec Maven + Java 17 (comme <java.version> dans le pom.xml)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# On copie les 2 dossiers nécessaires (le build part de la racine du projet)
COPY contracts ./contracts
COPY api ./api

WORKDIR /app/api
# Compile et produit le .jar dans target/ (tests déjà faits par la CI → on les saute)
RUN mvn -B -DskipTests package

# ---------- Étape 2 : lancer l'API ----------
# Image légère : seulement Java (JRE), pas Maven, pas le code source
FROM eclipse-temurin:17-jre
WORKDIR /app

# On récupère le .jar fabriqué à l'étape "build"
COPY --from=build /app/api/target/*.jar app.jar

# Le port de l'API (regarde server.port dans application.properties)
EXPOSE 8087

ENTRYPOINT ["java", "-jar", "app.jar"]