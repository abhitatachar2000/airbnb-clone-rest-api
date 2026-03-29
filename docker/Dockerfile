FROM eclipse-temurin@sha256:c323c722cc7f922337b0983b7e1bc891670c4be2a8402dbdd0e6feada72d6059
MAINTAINER abhishektatachar
COPY target/airbnb-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8005
ENTRYPOINT ["java", "-jar", "/app.jar"]