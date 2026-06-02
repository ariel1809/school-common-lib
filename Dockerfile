# ---- build stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copie stratégique des POM pour le cache Docker
COPY pom.xml ./
COPY common-lib/pom.xml common-lib/pom.xml
# Ajoutez ici les autres modules si common-lib en dépend
COPY student-service/pom.xml student-service/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
# ... autres services si nécessaire

# Téléchargement des dépendances (cache-friendly)
RUN mvn -pl common-lib -am -B -DskipTests dependency:go-offline || true

# Copie du code source
COPY common-lib/src common-lib/src
# Copiez les sources des modules dépendants si besoin
COPY student-service/src student-service/src

# Build du module common-lib + ses dépendances
RUN mvn -pl common-lib -am -B -DskipTests package

# ---- run stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copie du JAR généré (ajustez le chemin si le nom est différent)
COPY --from=build /workspace/common-lib/target/*.jar app.jar

# Port exposé (à adapter selon votre configuration)
EXPOSE 8080

# Lancement avec optimisation mémoire pour les free tiers
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
