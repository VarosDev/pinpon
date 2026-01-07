# Étape 1 : on compile
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Créer un dossier lib pour les dépendances
RUN mkdir lib

# Télécharger jSerialComm
ADD https://repo1.maven.org/maven2/com/fazecast/jSerialComm/2.10.4/jSerialComm-2.10.4.jar lib/jSerialComm.jar

# Télécharger Jackson (JSON)
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar lib/jackson-core.jar
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar lib/jackson-databind.jar
ADD https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar lib/jackson-annotations.jar

# On copie tout le code source
COPY src ./src

# On compile tout récursivement vers le dossier 'out' en incluant la lib
RUN mkdir out && javac -cp "lib/*" -d out -sourcepath src src/Main.java

# Étape 2 : image de runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# On copie les classes compilées
COPY --from=build /app/out .
# On copie les libs
COPY --from=build /app/lib ./lib

# On lance la classe Main avec le classpath
ENTRYPOINT ["java", "-cp", ".:lib/*", "Main"]
