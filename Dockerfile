# ---- build ---------------------------------------------------------------
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q org.apache.maven.plugins:maven-dependency-plugin:3.8.1:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- run -----------------------------------------------------------------
FROM tomcat:10.1-jre21-temurin
# Drop Tomcat's sample apps (manager, examples …): smaller attack surface.
RUN rm -rf /usr/local/tomcat/webapps/* \
 && useradd --system --uid 10001 --home /usr/local/tomcat suam \
 && chown -R suam /usr/local/tomcat
COPY --from=build --chown=suam /src/target/suam.war /usr/local/tomcat/webapps/suam.war
USER suam
EXPOSE 8080
CMD ["catalina.sh", "run"]
