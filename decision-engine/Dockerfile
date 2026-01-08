# =========================
# Étape 1 : build
# =========================
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Créer un dossier lib pour toutes les dépendances
RUN mkdir lib

# RabbitMQ + SLF4J
ADD https://repo1.maven.org/maven2/com/rabbitmq/amqp-client/5.21.0/amqp-client-5.21.0.jar lib/rabbitmq.jar
ADD https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar lib/slf4j-api.jar
ADD https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.13/slf4j-simple-2.0.13.jar lib/slf4j-simple.jar

# JSON Processing - Jackson
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar lib/jackson-core.jar
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar lib/jackson-databind.jar
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar lib/jackson-annotations.jar

# PostgreSQL JDBC Driver
ADD https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar lib/postgresql.jar

# HikariCP (Connection Pooling)
ADD https://repo1.maven.org/maven2/com/zaxxer/HikariCP/6.2.1/HikariCP-6.2.1.jar lib/hikaricp.jar

# Copier le code source (tous les packages)
COPY *.java .
COPY config config
COPY models models
COPY database database
COPY algorithm algorithm
COPY http http
COPY queue queue

# Compilation avec toutes les dépendances
RUN javac -cp "lib/*" DecisionEngine.java config/*.java models/*.java database/*.java algorithm/*.java http/*.java queue/*.java

# =========================
# Étape 2 : runtime
# =========================
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copier toutes les classes compilées
COPY --from=build /app/*.class .
COPY --from=build /app/config ./config
COPY --from=build /app/models ./models
COPY --from=build /app/database ./database
COPY --from=build /app/algorithm ./algorithm
COPY --from=build /app/http ./http
COPY --from=build /app/queue ./queue

# Copier toutes les dépendances
COPY --from=build /app/lib ./lib

# Classpath correct pour toutes les dépendances
ENTRYPOINT ["java", "-cp", ".:lib/*", "DecisionEngine"]
