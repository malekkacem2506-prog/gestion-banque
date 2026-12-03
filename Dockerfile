# Version web de « Gestion d'une Banque » dans un conteneur.
# Étape 1 : compilation avec Maven (les tests d'intégration ont besoin de MySQL : ils sont lancés par la CI).
FROM maven:3.9-eclipse-temurin-17 AS compilation
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Étape 2 : image d'exécution légère (seulement Java + le JAR)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=compilation /app/target/gestion-banque.jar .
# La connexion à MySQL est donnée par les variables DB_URL, DB_USER, DB_PASSWORD (voir docker-compose.yml)
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-jar", "gestion-banque.jar", "--web"]
