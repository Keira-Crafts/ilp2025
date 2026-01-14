#
# Build stage
#
FROM maven:3.9.9-amazoncorretto-21-debian AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests


#
# Runtime stage (DISTROLESS)
#
FROM gcr.io/distroless/java21-debian12

WORKDIR /app

COPY --from=build /app/target/IlpTutorial1*.jar /app/app.jar

EXPOSE 8080

CMD ["/app/app.jar"]