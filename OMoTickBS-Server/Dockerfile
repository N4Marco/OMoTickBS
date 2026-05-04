FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
# Copy file cấu hình build trước để cache dependencies
COPY pom.xml .
RUN mvn dependency:go-offline

# Copy mã nguồn và build
COPY src ./src
RUN mvn package -DskipTests

# Giai đoạn 2: Chạy ứng dụng
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Chỉ copy file jar đã build từ stage trước
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]