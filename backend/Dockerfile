FROM almalinux:9 AS builder

WORKDIR /app

RUN dnf install -y java-17-openjdk-devel maven && dnf clean all

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM almalinux:9

RUN dnf install -y java-17-openjdk && dnf clean all

WORKDIR /app

COPY --from=builder /app/target/smart-doc-qa-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]