FROM node:22-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

ARG VITE_BACKEND_URL
ARG VITE_MAPS_APIKEY
ARG VITE_CONTACT_EMAIL
ARG VITE_UMAMI_SRC
ARG VITE_UMAMI_WEBSITE_ID

RUN npm run build

FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
