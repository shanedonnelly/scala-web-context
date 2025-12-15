FROM sbtscala/scala-sbt:eclipse-temurin-jammy-17.0.8.1_1_1.9.6_3.3.1 AS builder

WORKDIR /app

# Copier les fichiers de configuration SBT
COPY build.sbt .
COPY project ./project

# Télécharger les dépendances
RUN sbt update

# Copier le code source
COPY src ./src

# Compiler et packager l'application
RUN sbt compile stage

# Image finale minimale
FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# Copier l'application compilée
COPY --from=builder /app/target/universal/stage /app

# Exposer le port
EXPOSE 8080

# Lancer l'application
CMD ["/app/bin/webcontext"]