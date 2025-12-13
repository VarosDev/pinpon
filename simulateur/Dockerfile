# Étape 1 : on compile
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# On copie tout le code source
COPY src ./src

# On compile tout récursivement vers le dossier 'out'
# -d out : dossier de destination
# src/**/*.java (ou find) : javac simple ne supporte pas ** par défaut sous Linux sh pur parfois,
# mais on peut passer le dossier source ou lister les fichiers.
# Le plus simple : compiler Main.java et laisser javac trouver les dépendances, 
# ou utiliser un find.
RUN mkdir out && javac -d out -sourcepath src src/Main.java

# Étape 2 : image de runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# On copie les classes compilées
COPY --from=build /app/out .

# On lance la classe Main
ENTRYPOINT ["java", "Main"]
