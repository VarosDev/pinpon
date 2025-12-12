# Étape 1 : compilation
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# On copie le code source
COPY DecisionEngine.java .

# On compile
RUN javac DecisionEngine.java

# Étape 2 : runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# On copie la classe compilée
COPY --from=build /app/DecisionEngine.class .

# Pas besoin d'exposer de port : c'est un worker qui appelle le backend
ENTRYPOINT ["java", "DecisionEngine"]
