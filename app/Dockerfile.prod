# ====== STAGE 1 : BUILD VITE ======
FROM node:20-alpine AS build

# Dossier de travail dans le container
WORKDIR /app

# Copie des fichiers de dépendances
COPY package*.json ./

# Installation des dépendances
RUN npm install

# Copie du reste du projet
COPY . .

# Build Vite -> génère /dist
RUN npm run build

# ====== STAGE 2 : SERVE AVEC NGINX ======
FROM nginx:1.27-alpine

# Config nginx pour une SPA Vite/React
COPY nginx.conf /etc/nginx/conf.d/default.conf

# On sert les fichiers statiques générés par Vite
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
