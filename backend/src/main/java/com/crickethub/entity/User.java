package com.crickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "users",
    indexes = {
        @Index(name = "idx_user_active", columnList = "is_active"),
        @Index(name = "idx_user_created_at", columnList = "created_at")
    }
)
public class User extends BaseEntity {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100)
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 40)
    @Column(name = "username", nullable = false, unique = true, length = 40)
    private String username;

    @Email(message = "Invalid email format")
    @Column(name = "email", nullable = true, unique = true, length = 150)
    private String email;

    @Size(max = 25)
    @Column(name = "phone", unique = true, length = 25)
    private String phone;

    @Column(name = "phone_verified")
    private Boolean phoneVerified = false;

    @Column(name = "email_verified")
    private Boolean emailVerified = false;

    @Column(name = "terms_accepted_at")
    private Instant termsAcceptedAt;

    @Size(max = 120)
    @Column(name = "location", length = 120)
    private String location;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_role", nullable = false, length = 30)
    private Role accountRole = Role.PLAYER;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "profile_picture_url", length = 255)
    private String profilePictureUrl;

    @Column(name = "profile_cover_url", length = 255)
    private String profileCoverUrl;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Size(max = 80)
    @Column(name = "country", length = 80)
    private String country;

    @Size(max = 20)
    @Column(name = "favorite_format", length = 20)
    private String favoriteFormat = "T20";

    @Size(max = 500)
    @Column(name = "bio", length = 500)
    private String bio;

    @OneToOne(mappedBy = "user")
    private Player playerProfile;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isPhoneVerified() {
        return Boolean.TRUE.equals(phoneVerified);
    }

    public void setPhoneVerified(boolean phoneVerified) {
        this.phoneVerified = phoneVerified;
    }

    public boolean isEmailVerified() {
        return Boolean.TRUE.equals(emailVerified);
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public Instant getTermsAcceptedAt() {
        return termsAcceptedAt;
    }

    public void setTermsAcceptedAt(Instant termsAcceptedAt) {
        this.termsAcceptedAt = termsAcceptedAt;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getAccountRole() {
        return accountRole;
    }

    public void setAccountRole(Role accountRole) {
        this.accountRole = accountRole != null ? accountRole : Role.PLAYER;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Player getPlayerProfile() {
        return playerProfile;
    }

    public void setPlayerProfile(Player playerProfile) {
        this.playerProfile = playerProfile;
    }

    public String getProfilePictureUrl() {
        return profilePictureUrl;
    }

    public void setProfilePictureUrl(String profilePictureUrl) {
        this.profilePictureUrl = profilePictureUrl;
    }

    public String getProfileCoverUrl() {
        return profileCoverUrl;
    }

    public void setProfileCoverUrl(String profileCoverUrl) {
        this.profileCoverUrl = profileCoverUrl;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getFavoriteFormat() {
        return favoriteFormat;
    }

    public void setFavoriteFormat(String favoriteFormat) {
        this.favoriteFormat = favoriteFormat;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }
}
