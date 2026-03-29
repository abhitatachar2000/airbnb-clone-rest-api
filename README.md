# airbnb-clone-rest-api

## ⚠️ Disclaimer

This project is **not** an exact replication of the original Airbnb backend service. It is a custom-built system designed and developed based on the requirements and principles of such a service, incorporating best practices in system design and software architecture. 

**This project is built exclusively for learning and educational purposes** and does not imitate or clone the original Airbnb project. It serves as a practical demonstration of building scalable, production-grade backend systems.

---

A production-grade Airbnb clone backend built with Spring Boot featuring JWT authentication, dynamic pricing (Strategy Pattern), pessimistic locking, Stripe webhooks, and materialized views for performance. Designed with scalable system design principles, secure REST APIs, and optimized booking, inventory, and payment workflows.

## Running the application

Use the included `Makefile` to build and start the app.

- `make build` — compile and package the application with Maven.
- `make docker-build` — build the Docker image using `docker/Dockerfile`.
- `make run` — start the application via `docker-compose` using `docker/docker-compose.yaml`.
- `make clean` — remove Maven build artifacts.

Example:

```bash
make docker-build
make run
```

If you only want to build the Docker image and run it separately, use:

```bash
make docker-build
```