# ---- build: compile and stage the Play app ----------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
ARG SBT_VERSION=1.10.7
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates && rm -rf /var/lib/apt/lists/* \
 && curl -fsSL "https://github.com/sbt/sbt/releases/download/v${SBT_VERSION}/sbt-${SBT_VERSION}.tgz" | tar xz -C /opt
ENV PATH="/opt/sbt/bin:${PATH}"
WORKDIR /src
# Resolve dependencies first so code changes do not re-download them.
COPY project/build.properties project/plugins.sbt project/
COPY build.sbt .
RUN sbt -batch update || true
COPY . .
RUN sbt -batch bootstrap/stage

# ---- run --------------------------------------------------------------------------------------
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 portfolio
WORKDIR /app
COPY --from=build /src/bootstrap/target/universal/stage /app
USER portfolio
EXPOSE 9000
ENV JAVA_OPTS="-Xms256m -Xmx768m"
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/9000 && printf "GET /api/health HTTP/1.0\r\n\r\n" >&3 && grep -q 200 <&3'
ENTRYPOINT ["/app/bin/portfolio", "-Dpidfile.path=/dev/null"]
