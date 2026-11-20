package com.example.notes.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {
        @Id
        private String id;
        @Column(length = 50)
        private String displayName; // facultatif : null si non renseigné
        @Column(unique = true, nullable = false)
        private String email;
        private String passwordHash;

        public User() {
        }

        public User(String id, String displayName, String email, String passwordHash) {
                this.id = id;
                this.displayName = displayName;
                this.email = email;
                this.passwordHash = passwordHash;
        }

        public String getId() {
                return id;
        }

        public void setId(String id) {
                this.id = id;
        }

        public String getDisplayName() {
                return displayName;
        }

        public void setDisplayName(String displayName) {
                this.displayName = displayName;
        }

        public String getEmail() {
                return email;
        }

        public void setEmail(String email) {
                this.email = email;
        }

        public String getPasswordHash() {
                return passwordHash;
        }

        public void setPasswordHash(String passwordHash) {
                this.passwordHash = passwordHash;
        }

}
