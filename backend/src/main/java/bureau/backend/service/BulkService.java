package bureau.backend.service;

import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.error.OfficeError;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class BulkService {
    private final OrderService orders;
    public BulkService(OrderService orders) { this.orders = orders; }

    public BulkResult apply(BulkInput input) {
        List<UUID> succeeded = new ArrayList<>();
        Map<UUID,String> errors = new LinkedHashMap<>();
        for (UUID id : new LinkedHashSet<>(input.ids())) {
            try {
                orders.applyAction(id,input);
                succeeded.add(id);
            } catch (OfficeError | IllegalArgumentException e) {
                errors.put(id,e.getMessage());
            } catch (ConcurrencyFailureException e) {
                errors.put(id,"Заказ изменился. Повторите операцию.");
            }
        }
        return new BulkResult(succeeded,errors);
    }
}
