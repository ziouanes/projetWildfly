# ---- Stage 1: build the WAR with Maven + download the MySQL JDBC driver ----
FROM maven:3.9-eclipse-temurin-11 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline \
 && mvn -B -q dependency:copy -Dartifact=com.mysql:mysql-connector-j:8.0.33 -DoutputDirectory=/app/driver \
 && mv /app/driver/mysql-connector-j-8.0.33.jar /app/driver/mysql-connector-j.jar
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Stage 2: run on WildFly 24 ----
FROM jboss/wildfly:24.0.0.Final

# Admin user for the management console (http://localhost:9990)
RUN /opt/jboss/wildfly/bin/add-user.sh admin Admin#123 --silent

# Install the MySQL driver and create the StudentDS datasource
COPY --from=build --chown=jboss:root /app/driver/mysql-connector-j.jar /tmp/mysql-connector-j.jar
COPY --chown=jboss:root docker/configure-datasource.cli /tmp/configure-datasource.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configure-datasource.cli \
 && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history /tmp/*.cli

# Database connection (override with -e at "docker run")
ENV DB_HOST=mysql_db \
    DB_PORT=3306 \
    DB_NAME=DB_DWM_FTA_ISGA \
    DB_USER=root \
    DB_PASSWORD=root

COPY --from=build /app/target/projetWildfly.war /opt/jboss/wildfly/standalone/deployments/

EXPOSE 8080 9990

CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0"]
