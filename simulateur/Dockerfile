# Étape 1 : on compile Main.java
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# On copie le fichier Java dans l'image
COPY Main.java .

# On compile
RUN javac Main.java

# Étape 2 : image de runtime plus légère
FROM eclipse-temurin:21-jre

WORKDIR /app

# On copie la classe compilée
COPY --from=build /app/Main.class .

# On lance la classe Main (pas de .jar ici)
ENTRYPOINT ["java", "Main"]
