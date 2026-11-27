package bureau.backend.service;

import bureau.backend.domain.*;
import bureau.backend.dto.AuthDtos.*;
import bureau.backend.error.InvalidLogin;
import bureau.backend.repository.*;
import bureau.backend.security.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final StaffRepository staff;
    private final RefreshRepository sessions;
    private final PasswordEncoder passwords;
    private final Tokens tokens;
    private final String dummyHash;

    private final AuditService audit;

    public AuthService(StaffRepository staff, RefreshRepository sessions, PasswordEncoder passwords, Tokens tokens, AuditService audit) {
        this.audit = audit;
        this.staff = staff;
        this.sessions = sessions;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = InvalidLogin.class)
    public TokensResponse login(Login request) {
        StaffAccount user = staff.findLockedByEmail(request.email().strip().toLowerCase(Locale.ROOT)).orElse(null);
        Instant now = Instant.now();
        if (user != null && user.lockedAt(now)) {
            failedLogin(user);
            throw new InvalidLogin();
        }
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = PasswordRules.fitsBCrypt(request.password()) && passwords.matches(request.password(), hash);
        if (user == null || !user.isActive()) {
            failedLogin(user);
            throw new InvalidLogin();
        }
        if (!matches) {
            user.recordFailure(now);
            failedLogin(user);
            throw new InvalidLogin();
        }
        user.clearFailures();
        audit.recordAs(user.getId(),"LOGIN","USER",user.getId(),"Вход в систему");
        return issueSession(user);
    }

    private void failedLogin(StaffAccount user) {
        UUID id = user == null ? null : user.getId();
        audit.recordAs(id,"LOGIN_FAILED","USER",id,"Неудачная попытка входа");
    }

    @Transactional
    public TokensResponse refresh(String raw) {
        String hash = tokens.hash(raw);
        UUID owner = sessions.owner(hash).orElseThrow(InvalidLogin::new);
        StaffAccount user = staff.findLockedById(owner).filter(StaffAccount::isActive)
                .orElseThrow(InvalidLogin::new);
        if (sessions.consume(hash, Instant.now()) != 1) {
            throw new InvalidLogin();
        }
        return issueSession(user);
    }

    @Transactional
    public void logout(String raw) {
        sessions.revoke(tokens.hash(raw));
    }

    @Transactional
    public void changePassword(UUID id, PasswordChange request) {
        StaffAccount user = staff.findLockedById(id).filter(StaffAccount::isActive).orElseThrow(InvalidLogin::new);
        if (!PasswordRules.fitsBCrypt(request.currentPassword())
                || !passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidLogin();
        }
        PasswordRules.check(request.newPassword());
        if (passwords.matches(request.newPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Укажите пароль, отличный от текущего.");
        }
        user.changePassword(passwords.encode(request.newPassword()));
        sessions.revokeAll(id);
        audit.recordAs(id,"PASSWORD_CHANGE","USER",id,"Смена пароля");
    }

    private TokensResponse issueSession(StaffAccount user) {
        String raw = tokens.newRefresh();
        sessions.save(new RefreshSession(tokens.hash(raw), user.getId(), Instant.now().plus(Tokens.REFRESH_LIFETIME)));
        return new TokensResponse(tokens.access(user), raw, Profile.from(user));
    }
}
