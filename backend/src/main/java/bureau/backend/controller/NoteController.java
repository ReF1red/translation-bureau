package bureau.backend.controller;

import bureau.backend.dto.AuthDtos.Profile;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.service.NoteService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/orders/{id}/notes")
@SecurityRequirement(name="bearer")
public class NoteController {
    private final NoteService notes;
    public NoteController(NoteService notes) { this.notes = notes; }

    @GetMapping
    public List<NoteView> history(@PathVariable UUID id) { return notes.history(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public NoteView add(@PathVariable UUID id, @Valid @RequestBody NoteInput input, @AuthenticationPrincipal Profile user) {
        return notes.save(id,null,user.id(),input);
    }
    @PutMapping("/{noteId}")
    public NoteView edit(@PathVariable UUID id, @PathVariable UUID noteId, @Valid @RequestBody NoteInput input,
                         @AuthenticationPrincipal Profile user) {
        return notes.save(id,noteId,user.id(),input);
    }
    @DeleteMapping("/{noteId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @PathVariable UUID noteId) { notes.delete(id,noteId); }
}
