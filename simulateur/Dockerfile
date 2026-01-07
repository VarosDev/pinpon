# =========================
# Étape 1 : BUILD
# =========================
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Copie du code source
COPY src ./src

# Dossier pour les libs
RUN mkdir lib

# =========================
# Dépendances Jackson (OBLIGATOIRES)
# =========================
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar lib/
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar lib/
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar lib/

# =========================
# Compilation de TOUTES les sources
# =========================
RUN mkdir out && \
    javac \
      -cp "lib/*" \
      -d out \
      $(find src -name "*.java")

# =========================
# Étape 2 : RUNTIME
# =========================
FROM eclipse-temurin:21-jre

WORKDIR /app

# Classes compilées
COPY --from=build /app/out .

# Librairies
COPY --from=build /app/lib ./lib

# =========================
# Lancement
# =========================
ENTRYPOINT ["java", "-cp", ".:lib/*", "Main"]
