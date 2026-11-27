package bureau.backend.controller;

import bureau.backend.dto.AdminDtos.*;
import bureau.backend.dto.AuthDtos.Profile;
import bureau.backend.service.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name="bearer")
public class AdminController {
    private final StaffService staff;
    private final AuditService audit;

    public AdminController(StaffService staff, AuditService audit) {
        this.staff = staff;
        this.audit = audit;
    }

    @GetMapping("/users")
    public Results<UserView> users(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return staff.list(page,size);
    }
    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody NewUser input) { return staff.create(input); }

    @PutMapping("/users/{id}")
    public UserView edit(@PathVariable UUID id, @Valid @RequestBody EditUser input, @AuthenticationPrincipal Profile actor) {
        return staff.edit(id,input,actor.id());
    }
    @PostMapping("/users/{id}/reset-password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@PathVariable UUID id, @Valid @RequestBody Reset input) { staff.reset(id,input); }

    @GetMapping("/audit")
    public Results<EventView> audit(@RequestParam(defaultValue="") String q, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="createdAt") String sort,
            @RequestParam(defaultValue="DESC") Sort.Direction direction) {
        return audit.list(q,page,size,sort,direction);
    }
}
