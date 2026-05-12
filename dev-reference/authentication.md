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
