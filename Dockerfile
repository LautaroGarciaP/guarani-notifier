FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --home /app --shell /usr/sbin/nologin notifier \
    && mkdir -p /data \
    && chown notifier:notifier /data
COPY --from=build /src/target/guarani-notifier.jar /app/guarani-notifier.jar
USER notifier
ENV STATE_PATH=/data/state.json
VOLUME ["/data"]
ENTRYPOINT ["java", "-jar", "/app/guarani-notifier.jar"]
CMD ["loop"]
