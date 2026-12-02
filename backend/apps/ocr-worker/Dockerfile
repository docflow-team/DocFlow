FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app

COPY backend/pom.xml ./pom.xml
COPY backend/message-contracts/pom.xml ./message-contracts/pom.xml
COPY backend/apps/api/pom.xml ./apps/api/pom.xml
COPY backend/apps/ocr-worker/pom.xml ./apps/ocr-worker/pom.xml
COPY backend/message-contracts/src ./message-contracts/src
COPY backend/apps/ocr-worker/src ./apps/ocr-worker/src

RUN mvn -B -ntp -pl apps/ocr-worker -am clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/apps/ocr-worker/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]