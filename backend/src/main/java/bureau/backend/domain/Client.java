package bureau.backend.domain;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "clients")
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 64)
    private String name;
    @Column(nullable = false, length = 64, unique = true)
    private String email;
    private String phone;
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private java.util.UUID publicId = java.util.UUID.randomUUID();

    public java.util.UUID getPublicId() { return publicId; }

    public void edit(String name, String email, String phone, Boolean active) {
        this.name = name.strip();
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.phone = phone == null || phone.isBlank() ? null : phone.strip();
        if (active != null) this.active = active;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }
}
