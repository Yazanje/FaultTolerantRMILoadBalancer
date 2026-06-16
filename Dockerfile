FROM maven:3.9.9-eclipse-temurin-11 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:11-jre
WORKDIR /app
COPY --from=build /app/target/classes /app/classes
ENV PORT=10000
EXPOSE 10000
CMD ["java", "-cp", "/app/classes", "distributedlb.WebDemoLauncher"]
