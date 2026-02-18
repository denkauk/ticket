FROM openjdk:18-ea-18-jdk
ADD pv-int.jar /opt/
WORKDIR /opt
ENTRYPOINT java --enable-preview -jar pv-int.jar --spring.profiles.active=dev