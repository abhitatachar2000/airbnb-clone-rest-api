# User Authentication and Authorization

For managing authentication, authorization and other security related aspects we make use of Spring Security in this project. 

## User Signup
User signup is a process of creating a new user. A new user can either be a customer (provided with permissions 'User'), or an admin (provided with permissions 'Admin').

A new user can be cerated by making a REST call as follows:
```bash
curl -X 'POST' \
  'http://localhost:8005/api/v1/auth/signup?isAdmin=true' \
  -H 'accept: application/json' \
  -H 'Content-Type: application/json' \
  -d '{
  "firstName": "TestFirstName",
  "lastName": "TestLastName",
  "dateOfBirth": "2020-05-11",
  "gender": "M",
  "email": "testUser@example.com",
  "password": "testPassword"
}'
```

Note that there is a `?isAdmin=true` query parameter as a part of the url, which determines weather the user is a customer, or an Admin. This is later used to assign permissions to the user. 

What happens in the background is that the call is received by the `UserAuthController` and it inturn invokes the `signUp()` method from the `AuthServiceImpl`. The incoming `UserDTO` object is now passed on to the `signUp()`.

The `signUp()` method would then convert the DTO into an `UserEntity`. While converting the DTO into an entity it makes us of `PasswordManager.encodePassword` to encode the password to `bCrypt` encoding, and also assigns the roles based on weather the user is a admin or not. 

> #### Info
> The `PasswordManager` actually makes use of Spring Security's `PasswordEncoderFactories.createDelegatingPasswordEncoder()` as the encoder for encoding passwords. The idea behind using the `createDelegatingPasswordEncoder()` method is to be able to change the password encoder going forward for the new entries while being backword compatible for the older, already created entries. Meaning, if there are 10 users who are already created using `bcrypt` encoder, and then we switch to `pbkdf2` for new entries, the older entries would still be authenticated using `bcrypt`, while the new ones will be authenticated using `pbkdf2`. This would avoid the need for migrating users, and at the same time does not cause a breaking change for old users. 
> 
> The passwords are stored like: `{bcrypt}$2a$10$dX...`, `{pbkdf2}5d923b44`
> 
> At the time of login (when incoming password needs to be matched against stored password), the `createDelegatingPasswordEncoder()` encoder, based on the login principle (the username) identifies what is the encoding method used while storing the password, encodes the incoming password using the same encoding method, and then matches the password.  

Finally, the user is stored in the `users` table (`UserEntity` entity class and `UserRepository` repository class).

The `UserEntity` class implements the `UserDetails` interface of Spring. And, the `UsersServiceImpl` implements the `UserDetialsService` interface. 

> #### Info
> **The `UserDetails` interface** - Spring does not know about our application's database schema. It does not where the principle's (user) data is stored. The `UserDetails` interface is the representation of the information that Spring needs to authenticate the user - for example the username, password, authorities (roles). The entity that stores the information of the users in the application's domain model implements this interface.
> 
> **The `UserDetailsService` interface** - The UserDetailsService interface provides with the methods required to extract the UserDetails object from the table/repository that stores the user data. 

## User Login

A user who has signed up previously can login and obtain a access token and a refresh token, which can then be used to access the authenticated endpoints. Why two tokes:
- The **Access Token** is a short-lived token, with an expiry set to 10 mins since the time the token is created. The access token  is sent with every API request and the server needs this token to validate weather the incoming request has sufficient authorities to access the resource. 
- The **Refresh Token** is a long-lived token with an expiry set to 24 hours since the time the token was created. The refresh token is securely stored by the client, with the primary intention of refreshing the access token when the current one expires.

Here is what happens in the background when the user tries to perform a login:
- The call is received by the `UserAuthController`, which further invokes the `AuthServiceImpl`'s login() method with the incoming `LoginDTO` object. 
- The `login()` method in the `AuthServiceImpl` makes use of the `AuthenticationManager` to authenticate the user.
  - The `AuthenticationManager` itself does not authenticate the user. It makes use of an `authenticate()` method which takes a token of type `UsernamePasswordAuthenticationToken`. The `UsernamePasswordAuthenticationToken` just contains the username and password details, but does not hold any authorities. 
  - The `authenticate()` method deligates the call to the `ProviderManager` which goes through all the available `AuthenticationProvider`s to identify the which one caters to the incoming token type.
  - The `AuthenticationProvider` has 2 methods - `supports()` and `authenticate()`. The `supports()` method describes which token type is supported. The `authenticate()` method authenticates the user. 
  - In our case, the `DaoAuthenticationProvider` is the concrete implementation of `AuthenticationProvider` that handles authentication for token type `UsernamePasswordAuthenticationToken`.
- The `authenticate()` method of the `DaoAuthenticationProvider` calls the `UserDetailsService`'s `loadUserByUsername()` method, to find the user by username, in this case it the user's email address. 
  - If no user is found, then a Bad Credentials error is returned. 
  - If a user is found, then the user's password is obtained to identify the encryption algorithm. The incoming password is also encrypted with the same algorithm and the two passwords are matched.
    - If the match fails then Bad Credentials error is returned. 
    - If there is a match, then the access token and refresh token is returned.

Here's the Mermaid diagram code:

```mermaid
sequenceDiagram
  autonumber
  participant C as UserAuthController
  participant S as AuthServiceImpl
  participant AM as AuthenticationManager
  participant PM as ProviderManager
  participant DP as DaoAuthenticationProvider
  participant UD as UserDetailsService
  participant PE as DelegatingPasswordEncoder

  C->>S: login(loginDTO)
  S->>AM: authenticate(UsernamePasswordAuthenticationToken(email, password))
  Note over AM: Token is unauthenticated —holds credentials only, no authorities

  AM->>PM: authenticate(token)
  PM->>PM: Iterate AuthenticationProviders, call supports() on each
  PM->>DP: supports(UsernamePasswordAuthenticationToken) → true
  PM->>DP: authenticate(token)

  DP->>UD: loadUserByUsername(email)

  alt User not found
    UD-->>DP: throws UsernameNotFoundException
    DP-->>S: masked as BadCredentialsException
    S-->>C: 401 Bad Credentials
  else User found
    UD-->>DP: UserDetails (UserEntity)
    DP->>PE: matches(rawPassword, storedHash)
    Note over PE: Reads {bcrypt} prefix from stored hash, delegates to BCryptPasswordEncoder

    alt Password mismatch
      PE-->>DP: false
      DP-->>S: BadCredentialsException
      S-->>C: 401 Bad Credentials
    else Password matches
      PE-->>DP: true
      DP-->>PM: authenticated token (principal=UserEntity, authorities set)
      PM-->>AM: authenticated token
      AM-->>S: Authentication object
      S->>S: jwtService.getAccessToken(user) + getRefreshToken(user)
      S-->>C: { access_token, refresh_token }
    end
  end
```

## Authorization

The endpoints which are not exempt from authorization need to be called with a Bearer token in the Authorization Header. The following is a curl example:
```bash
  curl --request GET \
  --url http://localhost:8005/api/v1/health \
  --header 'authorization: Bearer eyJhbGc....'
```

What happens in the background:
- There is a once-per-request filter `JWTAuthFilter` that interrupts each request to check if the request is invoked with a valid bearer token in the Authorization header. 
- The `JWTAuthFilter` makes use of `JwtService`'s `getUserIDFromJwtToken()` method to fetch the userId from the jwt token.
  - If the token is invalid, the userId would be returned as null.
- If the userId is valid, and the security context is not yet set, then the corresponding UserEntity is extracted using the `UserRepository`'s `findUserById()` method.
  - If no user is found for the given id, then an exception is thrown and user receives a 401 error. 
- If the `UserEntity` is found, then the users authorities are extracted from the JWT token using the `JwtService`'s `getAuthoritiesFromJwtToken()` method.
- Finally, we create a `UsernamePasswordAuthenticationToken` using the username as the principle, and the extracted authorities, and set the token in the security context. 

To restrict access to the resources we make use of the `@PreAuthorize` annotation to authorize users before they access certain methods. Example:
```bash
@PreAuthorize("hasRole('ADMIN')")
@GetMapping("/admin/users")
public List<User> getAllUsers() { ... }
```