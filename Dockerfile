# Use an official Tomcat image as the base image
FROM tomcat:latest

# Remove default webapps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy the WAR file into the Tomcat webapps directory
COPY ./web/target/smu-ahoi-service-web-1.0.war /usr/local/tomcat/webapps/ROOT.war

# Expose port 8080 for Tomcat
EXPOSE 8080

# Start Tomcat when the container launches
CMD ["catalina.sh", "run"]