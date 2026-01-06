FROM node:20-alpine

WORKDIR /app

COPY package*.json ./
RUN npm install

# le code sera bind-mount via docker-compose, donc pas besoin de COPY . .
EXPOSE 5173

CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0", "--port", "5173"]
