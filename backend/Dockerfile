# Imagen del backend para producción (Render). Se construye en dos etapas: la primera compila con el
# JDK, y la segunda, que es la que se publica, lleva solo Java y la app.

# ---------- 1. Compilar ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build

# Primero solo lo que define las dependencias: mientras el pom.xml no cambie, Docker reutiliza esta
# capa y no las vuelve a descargar.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh mvnw -B -q dependency:go-offline

COPY src src
# Los tests corren en GitHub Actions: necesitan Docker para levantar PostgreSQL.
RUN sh mvnw -B -q package -DskipTests && cp target/*.jar app.jar
# Separa las librerías de la app: arranca más rápido que con todo dentro de un único .jar.
RUN java -Djarmode=tools -jar app.jar extract --destination extracted

# ---------- 2. Ejecutar ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system megagym
COPY --from=build /build/extracted/lib lib
COPY --from=build /build/extracted/app.jar app.jar
USER megagym

# El plan gratis de Render tiene 512 MB de memoria y muy poca CPU:
# - MaxRAMPercentage: la mitad para los datos de la app; el resto lo usa Java para funcionar.
# - UseSerialGC y TieredStopAtLevel=1: gastan menos memoria y arrancan antes.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"

EXPOSE 8080
# Escrito como lista (sin shell): Java recibe directo la señal de apagado y termina las solicitudes en curso.
ENTRYPOINT ["java", "-jar", "app.jar"]
