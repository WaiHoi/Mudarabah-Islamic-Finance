#FROM maven:3.9.4-openjdk-17 AS builder
#COPY . .
#RUN mvn clean package -DskipTests -B
#
## Use an official Tomcat image as the base image
#FROM tomcat:latest
#
## Remove default webapps
#RUN rm -rf /usr/local/tomcat/webapps/*
#
## Copy the WAR file in builder into the Tomcat webapps directory
#COPY --from=builder /build/web/target/smu-ahoi-service-web-1.0.war /usr/local/tomcat/webapps/ROOT.war
#
## Expose port 8080 for Tomcat
#EXPOSE 8080
#
## Start Tomcat when the container launches
#CMD ["catalina.sh", "run"]

FROM maven:latest AS builder
WORKDIR /build
COPY . .
RUN mvn clean package -DskipTests

FROM tomcat:latest
COPY --from=builder /build/web/target/*.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
CMD ["catalina.sh", "run"]