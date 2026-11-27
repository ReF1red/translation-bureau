package bureau.backend.service;

import bureau.backend.domain.Client;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.error.OfficeError;
import bureau.backend.repository.ClientRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ClientService {
    private final ClientRepository clients;
    private final AuditService audit;

    public ClientService(ClientRepository clients, AuditService audit) {
        this.audit = audit; this.clients = clients; }

    @Transactional(readOnly=true)
    public List<ClientView> list() {
        return clients.findAll(Sort.by("name","id")).stream().map(this::view).toList();
    }

    public Client require(long id) {
        return clients.findById(id).orElseThrow(() -> OfficeError.missing("Клиент не найден."));
    }

    public ClientView save(Long id, ClientInput input) {
        Client client = id == null ? new Client() : require(id);
        client.edit(input.name(),input.email(),input.phone(),input.active());
        clients.saveAndFlush(client);
        audit.record(id == null ? "CLIENT_CREATE" : "CLIENT_EDIT","CLIENT",client.getPublicId(),client.getName());
        return view(client);
    }

    private ClientView view(Client c) {
        return new ClientView(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.isActive());
    }
}
