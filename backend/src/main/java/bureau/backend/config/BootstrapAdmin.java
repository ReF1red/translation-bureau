package bureau.backend.config;

import bureau.backend.domain.*;
import bureau.backend.repository.StaffRepository;
import bureau.backend.security.PasswordRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Component
public class BootstrapAdmin implements CommandLineRunner {
    private final StaffRepository staff;
    private final PasswordEncoder passwords;
    private final String email;
    private final String initialPassword;

    public BootstrapAdmin(StaffRepository staff, PasswordEncoder passwords,
                          @Value("${BOOTSTRAP_ADMIN_EMAIL}") String email,
                          @Value("${BOOTSTRAP_ADMIN_PASSWORD}") String initialPassword) {
        this.staff = staff;
        this.passwords = passwords;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (staff.count() == 0) {
            PasswordRules.check(initialPassword);
            staff.save(new StaffAccount(email, "Администратор", Role.ADMIN, passwords.encode(initialPassword)));
        }
    }
}
