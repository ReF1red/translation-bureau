package bureau.backend.service;

import bureau.backend.domain.StaffAccount;
import bureau.backend.dto.AdminDtos;
import bureau.backend.dto.AdminDtos.*;
import bureau.backend.error.OfficeError;
import bureau.backend.repository.*;
import bureau.backend.security.PasswordRules;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional
public class StaffService {
    private final StaffRepository staff;
    private final RefreshRepository sessions;
    private final PasswordEncoder passwords;
    private final AuditService audit;

    public StaffService(StaffRepository staff, RefreshRepository sessions, PasswordEncoder passwords, AuditService audit) {
        this.staff = staff;
        this.sessions = sessions;
        this.passwords = passwords;
        this.audit = audit;
    }

    @Transactional(readOnly=true)
    public Results<UserView> list(int page, int size) {
        return Results.from(staff.findAll(AdminDtos.page(page,size,Sort.by("displayName","id"))).map(UserView::from));
    }

    public UserView create(NewUser input) {
        PasswordRules.check(input.temporaryPassword());
        var user = new StaffAccount(input.email().strip().toLowerCase(Locale.ROOT), input.displayName().strip(),
                input.role(), passwords.encode(input.temporaryPassword()));
        staff.saveAndFlush(user);
        audit.record("USER_CREATE","USER",user.getId(),"Создан сотрудник " + user.getEmail());
        return UserView.from(user);
    }

    public UserView edit(UUID id, EditUser input, UUID current) {
        var user = locked(id);
        if (id.equals(current) && (!input.active() || input.role() != user.getRole()))
            throw OfficeError.conflict("Нельзя отключить свою учётную запись или снять свою роль.");
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (user.edit(email,input.displayName().strip(),input.role(),input.active())) sessions.revokeAll(id);
        audit.record("USER_EDIT","USER",id,"Изменены данные сотрудника " + email);
        return UserView.from(user);
    }

    public void reset(UUID id, Reset input) {
        PasswordRules.check(input.temporaryPassword());
        var user = locked(id);
        user.resetPassword(passwords.encode(input.temporaryPassword()));
        sessions.revokeAll(id);
        audit.record("PASSWORD_RESET","USER",id,"Назначен временный пароль");
    }

    private StaffAccount locked(UUID id) {
        return staff.findLockedById(id).orElseThrow(() -> OfficeError.missing("Сотрудник не найден."));
    }
}
