package com.clone.airbnb.entities;

import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Entity(name = "users")
public class UserEntity implements UserDetails {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Getter
    @Setter
    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Getter
    @Setter
    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Getter
    @Setter
    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Getter
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false)
    private Gender gender;

    // not using a separate getter here since there is already getUsername() returning this value.
    @Setter
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Setter
    @Getter
    @Column(name = "password", nullable = false)
    private String password;

    @Getter
    @Setter
    @Column(name = "created_at", nullable = false)
    private String createdAt;

    @Getter
    @Setter
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Column(name = "role")
    @Enumerated(EnumType.STRING)
    private Set<Roles> roles;

    @Setter
    @Column(name = "isEnabled")
    private boolean isEnabled;

    @Getter
    @Setter
    @Column(name = "update_version")
    private Integer updateVersion;

    @Getter
    @Setter
    @Column(name = "user_version")
    private Integer userVersion;

    @Override
    public boolean isEnabled() {
        return this.isEnabled;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<Roles> grantedRoles = getRoles();
        return grantedRoles.stream()
                .map(role -> new SimpleGrantedAuthority(
                        String.format("ROLE_%s", role))).collect(Collectors.toSet()
                );
    }

    @Override
    public @Nullable String getPassword() {
        return this.password;
    }

    @Override
    public String getUsername() {
        return this.email;
    }

    public UserEntity(String firstName,
                      String lastName,
                      LocalDate dateOfBirth,
                      Gender gender,
                      String email,
                      String password,
                      String createdAt,
                      Set<Roles> roles
                      ) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
        this.roles = roles;
        this.isEnabled = true;
        this.updateVersion = 1;
        this.userVersion = 1;
    }

    public UserEntity(String firstName,
                      String lastName,
                      LocalDate dateOfBirth,
                      Gender gender,
                      String email,
                      String password,
                      String createdAt,
                      Set<Roles> roles,
                      boolean isEnabled,
                      Integer updateVersion,
                      Integer userVersion) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
        this.roles = roles;
        this.isEnabled = isEnabled;
        this.updateVersion = updateVersion;
        this.userVersion = userVersion;
    }

    public UserEntity() {}
}
