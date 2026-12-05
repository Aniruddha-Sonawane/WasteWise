# ---- build stage: compile and package the WAR with Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- run stage: Tomcat 10.1 on Java 17 ----
FROM tomcat:10.1-jdk17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/ROOT.war /usr/local/tomcat/webapps/ROOT.war
ENV TZ=Asia/Kolkata \
    JAVA_OPTS="-Duser.timezone=Asia/Kolkata -Xmx384m"
EXPOSE 8080
# Many hosts (Render, Railway, Heroku-style) inject $PORT; bind Tomcat to it when present.
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
