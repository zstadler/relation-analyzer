FROM maven:3.9-eclipse-temurin-8-noble AS build

COPY src /build/src
COPY pom.xml /build

ARG REVISION
RUN cd /build \
    && mvn package ${REVISION:+"-Dapp.revision=$REVISION"} \
    && mkdir ROOT \
    && (cd ROOT && jar xvf /build/target/relation-analyzer.war)

FROM tomcat:9-jre8-temurin-noble

ENV OVERPASS_URL=https://overpass-api.de/api/interpreter
ENV RA_MAX_HEAP=512m

COPY --from=build /build/ROOT /usr/local/tomcat/webapps/ROOT

COPY docker-entrypoint.sh /

HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --start-interval=1s \
    CMD curl -sf -o /dev/null http://localhost:8080/ || exit 1

CMD ["/docker-entrypoint.sh"]

