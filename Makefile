APP_NAME=airbnb
VERSION=local
JAR=target/airbnb-0.0.1-SNAPSHOT.jar

.PHONY: build docker-build run clean

build:
	mvn clean package

docker-build: build
	docker build -f docker/Dockerfile -t $(APP_NAME):$(VERSION) .

run:
	docker-compose -f docker/docker-compose.yaml up

clean:
	mvn clean
