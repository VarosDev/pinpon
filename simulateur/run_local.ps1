# Script de lancement local (Windows)
# Permet l'accès au port série COM3

$ErrorActionPreference = "Stop"

# 1. Création des dossiers
if (!(Test-Path "lib")) { mkdir lib }
if (!(Test-Path "out")) { mkdir out }

# 2. Téléchargement des dépendances si absentes
function Download-If-Missing ($url, $file) {
    if (!(Test-Path "lib\$file")) {
        Write-Host "Telechargement de $file..."
        Invoke-WebRequest -Uri $url -OutFile "lib\$file"
    }
}

Download-If-Missing "https://repo1.maven.org/maven2/com/fazecast/jSerialComm/2.10.4/jSerialComm-2.10.4.jar" "jSerialComm.jar"
Download-If-Missing "https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar" "jackson-core.jar"
Download-If-Missing "https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar" "jackson-databind.jar"
Download-If-Missing "https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar" "jackson-annotations.jar"
Download-If-Missing "https://jdbc.postgresql.org/download/postgresql-42.7.2.jar" "postgresql.jar"

# 3. Compilation
Write-Host "Compilation..."
$sources = Get-ChildItem -Path src -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
javac -cp "lib/*" -d out $sources

# 4. Configuration Environnement
# 4. Configuration Environnement
# Lecture du fichier .env parent pour récupérer le mot de passe réel
$envPath = "../.env"
if (Test-Path $envPath) {
    Write-Host "Chargement de la configuration depuis .env..."
    Get-Content $envPath | ForEach-Object {
        if ($_ -match "^\s*([^#=]+)=(.*)$") {
            $key = $matches[1].Trim()
            $value = $matches[2].Trim()
            
            # Enlever les guillemets simples ou doubles si présents autour de la valeur
            if ($value -match "^['""](.*)['""]$") {
                $value = $matches[1]
            }
            
            if ($key -eq "POSTGRES_PASSWORD") { $env:POSTGRES_PASSWORD = $value }
            if ($key -eq "POSTGRES_USER") { $env:POSTGRES_USER = $value }
            if ($key -eq "POSTGRES_DB") { $env:POSTGRES_DB = $value }
            if ($key -eq "POSTGRES_HOST") { $env:POSTGRES_HOST = $value }
            if ($key -eq "POSTGRES_PORT") { $env:POSTGRES_PORT = $value }
            if ($key -eq "KEYCLOAK_URL") { $env:KEYCLOAK_URL = $value }
            if ($key -eq "KEYCLOAK_REALM") { $env:KEYCLOAK_REALM = $value }
            if ($key -eq "KEYCLOAK_CLIENT_ID") { $env:KEYCLOAK_CLIENT_ID = $value }
            if ($key -eq "KEYCLOAK_CLIENT_SECRET") { $env:KEYCLOAK_CLIENT_SECRET = $value }
            if ($key -eq "KEYCLOAK_USER_JAVA") { $env:KEYCLOAK_USER_JAVA = $value }
            if ($key -eq "KEYCLOAK_PASSWORD_JAVA") { $env:KEYCLOAK_PASSWORD_JAVA = $value }
            if ($key -eq "API_GPS") { $env:API_URL = $value } # Mapping API_GPS to API_URL if needed, or just let it default
        }
    }
} else {
    Write-Host "ATTENTION: Fichier .env introuvable, utilisation des valeurs par defaut."
    $env:POSTGRES_DB = "pinpon_db"
    $env:POSTGRES_USER = "pinpon"
    $env:POSTGRES_PASSWORD = "pinpon"
}

# Defaults if not set
if (-not $env:POSTGRES_HOST) { $env:POSTGRES_HOST = "localhost" }
if (-not $env:POSTGRES_PORT) { $env:POSTGRES_PORT = "5432" }
$env:SERIAL_PORT = "COM3"
$env:INCIDENT_INTERVAL = "5000"

# 5. Lancement
Write-Host "Lancement du Simulateur..."
java -cp 'out;lib/*' Main $args
