# Đặt trùng phiên bản node với github, dev envir cho ổn định
FROM node:25-alpine AS builder
WORKDIR /app

# Copy package.json và package-lock.json vào container để cài deps
COPY package*.json ./
RUN npm install

# Copy toàn bộ mã nguồn vào container, inject biến môi trường
COPY . .
ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
ARG VITE_MAPBOX_TOKEN
ENV VITE_MAPBOX_TOKEN=$VITE_MAPBOX_TOKEN
RUN npm run build

# Serve nội dung đã build bằng Nginx
FROM nginx:alpine
# Xóa cấu hình mặc định của nginx thay bằng cấu hình builder bên trên, kèm custom config
RUN rm -rf /usr/share/nginx/html/*
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html

# Cổng mặc định của web
EXPOSE 80

# Chạy nginx ở foreground để container không tự động dừng
CMD ["nginx", "-g", "daemon off;"]