# OpenAPI Documentation Practices

This document describes the conventions and practices we use in this project to create OpenAPI documentation for our Spring Boot REST API.

## 1. Overview

We use `springdoc-openapi` to generate OpenAPI documentation from controller annotations and DTO metadata.
The generated documentation is exposed under the paths configured in `src/main/resources/application.yaml`:

- `/docs/api-docs`
- `/docs/index.html`

The source of truth for API documentation comes from:

- controller-level annotations such as `@Tag`
- operation-level annotations such as `@Operation`
- response metadata with `@ApiResponses`
- request body metadata with `@RequestBody`
- schema inference from DTOs
- validation annotations on DTO fields

## 2. Controller and Operation Annotations

A controller should be tagged with a descriptive `@Tag` and every public endpoint should document its purpose with `@Operation`.

Example from `HealthCheckController`:

```java
@Tag(name = "Application Health Check")
@RestController
@RequestMapping("/api/v1/health")
public class HealthCheckController {

    @Operation(summary = "Check the application health.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Application health status is displayed.",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = HealthConfig.class))),
        @ApiResponse(responseCode = "404", description = "Application is down", content = @Content)
    })
    @GetMapping
    public ResponseEntity<?> checkHealth() {
        // ...
    }
}
```

### Best practices

- Use `@Tag` to group endpoints by feature area.
- Use `@Operation(summary = "...")` for a short, human-friendly description.
- Prefer `@Operation(description = "...")` when you need a longer explanation.

## 3. Documenting Responses with `@ApiResponses`

`@ApiResponses` is how we declare all expected HTTP responses for an endpoint.
This includes successful responses and error conditions.

### Recommended pattern

- Always document `200`/`201` responses with the returned DTO schema.
- Document common error responses such as `400`, `401`, `403`, `404`, `500`.
- If a response has no body, use `content = @Content`.

Example:

```java
@ApiResponses(value = {
    @ApiResponse(responseCode = "200", description = "User created successfully",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = UserDTO.class))),
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content),
    @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
    @ApiResponse(responseCode = "500", description = "Internal server error", content = @Content)
})
```

## 4. Documenting Request Bodies with OpenAPI `@RequestBody`

For POST, PUT, PATCH, or any endpoint that consumes JSON input, use the OpenAPI request body annotation.
This is the annotation from `io.swagger.v3.oas.annotations.parameters.RequestBody`, not the Spring `org.springframework.web.bind.annotation.RequestBody`.

Example:

```java
@PostMapping("/users")
@Operation(summary = "Create a new user")
@ApiResponses(value = {
    @ApiResponse(responseCode = "201", description = "User created successfully",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = UserDTO.class))),
    @ApiResponse(responseCode = "400", description = "Invalid request data", content = @Content)
})
public ResponseEntity<UserDTO> createUser(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "User creation payload",
                required = true,
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = CreateUserDTO.class)))
        @Valid @RequestBody CreateUserDTO request) {
    // ...
}
```

### Key points

- The OpenAPI `@RequestBody` annotation documents the expected JSON schema.
- `required = true` should be used when the body is mandatory.
- `content = @Content(mediaType = "application/json", schema = @Schema(implementation = ...))` links the request to a DTO type.
- Use Spring's `@RequestBody` on the method parameter together with `@Valid` when validation is required.

## 5. Using JSR-303 / Jakarta Validation in DTOs

DTO classes should declare validation rules using JSR-303 annotations such as:

- `@NotNull`
- `@NotBlank`
- `@NotEmpty`
- `@Size`
- `@Email`
- `@Pattern`
- `@Positive`, `@PositiveOrZero`, `@Min`, `@Max`
- `@Past`, `@Future`

Spring automatically validates `@Valid` request bodies and returns `400 Bad Request` for invalid input.
`springdoc-openapi` also uses these annotations to enhance the generated schema by marking required properties and capturing constraints.

### Example DTO

```java
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateUserDTO {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 64)
    private String password;

    @Email(message = "Email must be valid")
    private String email;

    // getters/setters
}
```

### How validation improves OpenAPI docs

When a DTO property is annotated with validation constraints, the OpenAPI schema can include:

- required fields
- minimum / maximum length
- regex patterns
- format hints such as `email`

This makes the generated API documentation more useful for API consumers.

## 6. Practical guidelines for this project

1. Use `@Operation` for every public endpoint.
2. Use `@ApiResponses` to list success and error responses.
3. For request DTOs, use OpenAPI `@RequestBody` to document the expected schema.
4. Always annotate DTO fields with JSR-303 constraints.
5. Add `@Valid` to controller request parameters so validation is enforced at runtime.
6. Keep DTOs distinct for request and response shapes when input and output differ.

## 7. Example end-to-end endpoint documentation

```java
@Tag(name = "Users")
@RestController
@RequestMapping("/api/v1/users")
public class UsersController {

    @Operation(summary = "Register a new user")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "User registered successfully",
                content = @Content(mediaType = "application/json",
                        schema = @Schema(implementation = UserDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
        @ApiResponse(responseCode = "409", description = "User already exists", content = @Content)
    })
    @PostMapping
    public ResponseEntity<UserDTO> register(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Registration payload",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CreateUserDTO.class)))
            @Valid @RequestBody CreateUserDTO request) {
        // ...
    }
}
```