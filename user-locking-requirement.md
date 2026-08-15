# Lock user if login attempted using wrong password for 5 consicutive times

### Requirement
- If the user logs in using wrong password for 5 times consiqutively, then lock the user for 10 mins.
- If the user tries to login during this 10 mins then the user recievies a user is locked error. 
- The user is unlocked only after the 10 mins lock period is completed. 

### High Level Design
- We should make use of effective interaction between a redis cache and the DB for achieving this. 
- The UserEntity table would now have two more columns: 
    - number_of_incorrect_attempts, 
    - locked_until
- The redis cache would have the following structure:
    - key - email address of the user
    - values - this will store two things again 1. number_of_incorrect_attempts, locked_until
- High level overview of the process:
    - Case1: The user logs in with the correct password on the first go, the user receives the access_token, and the refresh token as expected. 
    - Case2: The user logs in with the wrong password for the first time:
        - Load the state from the DB (at this point, the user is not locked, the count of "number_of_incorrect_attempts" would be 0). 
        - Add the state to cache with count 1. 
    