package bureau.backend.controller;

import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.service.ClientService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/clients")
@SecurityRequirement(name="bearer")
public class ClientController {
    private final ClientService clients;
    public ClientController(ClientService clients) { this.clients = clients; }

    @GetMapping
    public List<ClientView> list() { return clients.list(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ClientView create(@Valid @RequestBody ClientInput input) { return clients.save(null, input); }
    @PutMapping("/{id}")
    public ClientView edit(@PathVariable long id, @Valid @RequestBody ClientInput input) { return clients.save(id, input); }
}
