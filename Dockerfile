# ============================================================
#  Agence Immobiliere — image Docker (Java 21 + Spring Boot)
#  Utilisee par Render et Railway (build multi-etapes)
# ============================================================

# --- Etape 1 : construction du WAR ---
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN chmod +x mvnw && ./mvnw clean package -DskipTests

# --- Etape 2 : execution (JRE seul, image legere) ---
FROM eclipse-temurin:21-jre
WORKDIR /app

# WAR executable (Tomcat embarque)
COPY --from=build /app/target/agence-immobiliere-1.0.0.war app.war

# Photos de demonstration (uploads/biens/**) + dossiers d'upload
COPY --from=build /app/uploads /app/uploads
RUN mkdir -p /app/uploads/biens /app/uploads/messages

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.war"]
