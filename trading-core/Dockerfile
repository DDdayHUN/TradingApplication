# syntax=docker/dockerfile:1

###################################################
# Build
###################################################

FROM eclipse-temurin:21-jdk AS build

WORKDIR /build

COPY . .

RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

RUN --mount=type=cache,target=/root/.gradle,sharing=locked \
    ./gradlew :trading-core:bootJar \
    --no-daemon \
    --build-cache

RUN java -Djarmode=tools \
    -jar trading-core/build/libs/tradingApp.jar \
    extract --layers --destination extracted

###################################################
# Runtime
###################################################

FROM eclipse-temurin:21-jre AS runtime

WORKDIR /app

RUN groupadd --system spring && \
    useradd --system --gid spring spring && \
    mkdir -p /app/logs && \
    chown spring:spring /app/logs

COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
COPY --from=build /build/trading-core/src/main/resources/backtest/ /app/resources/backtest/

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "tradingApp.jar"]