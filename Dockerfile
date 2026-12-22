# ============================================================
# Runtime stage
# ============================================================
# syntax=docker/dockerfile:1

FROM eclipse-temurin:21-jre

WORKDIR /app

# Install Zscaler CA certificate
RUN --mount=type=secret,id=zscaler_ca,target=/tmp/zscaler-root-ca.crt \
    keytool -importcert \
    -trustcacerts \
    -alias zscaler-root-ca \
    -file /tmp/zscaler-root-ca.crt \
    -cacerts \
    -storepass changeit \
    -noprompt

COPY addressbook-app/target/addressbook-app.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]