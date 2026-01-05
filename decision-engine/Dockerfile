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

# Copier le code source
COPY DecisionEngine.java .

# Compilation avec toutes les dépendances
RUN javac -cp "lib/*" DecisionEngine.java

# =========================
# Étape 2 : runtime
# =========================
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copier la classe compilée
COPY --from=build /app/DecisionEngine.class .

# Copier toutes les dépendances
COPY --from=build /app/lib ./lib

# Classpath correct pour toutes les dépendances
ENTRYPOINT ["java", "-cp", ".:lib/*", "DecisionEngine"]
