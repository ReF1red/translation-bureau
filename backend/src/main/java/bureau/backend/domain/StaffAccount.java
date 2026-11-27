package bureau.backend.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

@Entity
@Table(name = "staff_accounts")
public class StaffAccount {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String email;
    private String displayName;
    @Enumerated(EnumType.STRING)
    private Role role;
    private String passwordHash;
    private boolean active = true;
    private boolean temporaryPassword = true;
    private long passwordVersion;
    private int failedAttempts;
    private Instant lockedUntil;

    protected StaffAccount() {}

    public StaffAccount(String email, String displayName, Role role, String passwordHash) {
        this.email = email;
        this.displayName = displayName;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    public boolean edit(String email, String name, Role role, boolean active) {
        boolean accessChanged = !this.email.equals(email) || this.role != role || this.active != active;
        this.email = email;
        this.displayName = name;
        this.role = role;
        this.active = active;
        if (accessChanged) passwordVersion++;
        return accessChanged;
    }

    public void resetPassword(String hash) {
        changePassword(hash);
        temporaryPassword = true;
    }

    public void recordFailure(Instant now) {
        if (++failedAttempts >= 5) {
            lockedUntil = now.plus(Duration.ofMinutes(5));
            failedAttempts = 0;
        }
    }

    public void clearFailures() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public void changePassword(String hash) {
        passwordHash = hash;
        passwordVersion++;
        temporaryPassword = false;
        clearFailures();
    }

    public boolean lockedAt(Instant now) { return lockedUntil != null && lockedUntil.isAfter(now); }
    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public Role getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isActive() { return active; }
    public boolean isTemporaryPassword() { return temporaryPassword; }
    public long getPasswordVersion() { return passwordVersion; }
}
