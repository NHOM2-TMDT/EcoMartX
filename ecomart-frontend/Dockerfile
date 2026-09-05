# ============================================================
# Dockerfile - EcoMart Frontend (React + Vite + Nginx)
# ============================================================

# Stage 1: Build stage
FROM node:20-alpine AS builder
WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .
RUN npm run build

# Stage 2: Production Nginx Server
FROM nginx:alpine
WORKDIR /usr/share/nginx/html

# Xóa file mặc định của Nginx
RUN rm -rf ./*

# Copy build artifacts từ builder stage
COPY --from=builder /app/dist .
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Sinh self-signed cert mặc định cho HTTPS local (compose map 3000:443).
# Cảnh báo "Not Secure" trên trình duyệt là bình thường, bấm Proceed để tiếp tục.
RUN apk add --no-cache openssl && \
    mkdir -p /etc/nginx/ssl && \
    openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
      -keyout /etc/nginx/ssl/localhost.key \
      -out /etc/nginx/ssl/localhost.crt \
      -subj "/CN=localhost" && \
    apk del openssl

EXPOSE 80 443
CMD ["nginx", "-g", "daemon off;"]
