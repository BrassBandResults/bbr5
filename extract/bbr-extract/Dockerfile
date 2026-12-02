FROM eclipse-temurin:25-jdk as builder

COPY . /app

WORKDIR /app

RUN ./mvnw --batch-mode package -DskipTests

FROM eclipse-temurin:25-jre-jammy

COPY --from=builder /app/target/bbr-extract*.jar /bbr-extract.jar

CMD ["java" , "-Djava.security.egd=file:/dev/./urandom", "-jar", "/bbr5-extract.jar"]
