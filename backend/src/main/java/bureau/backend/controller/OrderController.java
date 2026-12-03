package bureau.backend.controller;

import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.filter.OrderFilter;
import bureau.backend.service.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name="bearer")
public class OrderController {
    private final OrderService orders;
    private final BulkService bulk;
    public OrderController(OrderService orders, BulkService bulk) { this.orders = orders; this.bulk = bulk; }

    @GetMapping
    public OrdersPage list(@ParameterObject @ModelAttribute OrderFilter filter, @RequestParam(defaultValue="0") int page,
                           @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="createdAt") String sort,
                           @RequestParam(defaultValue="DESC") Sort.Direction direction) {
        return orders.list(filter,OrderFilter.sorting(sort,direction),page,size);
    }
    @GetMapping("/{id}")
    public OrderView get(@PathVariable UUID id) { return orders.get(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public OrderView create(@Valid @RequestBody OrderInput input) {
        return orders.create(input);
    }
    @PutMapping("/{id}")
    public OrderView edit(@PathVariable UUID id, @Valid @RequestBody OrderInput input) {
        return orders.update(id,input);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable UUID id, @RequestParam(required=false) Long version) {
        orders.archive(id,true,version);
    }
    @PostMapping("/{id}/restore") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restore(@PathVariable UUID id, @RequestParam(required=false) Long version) {
        orders.archive(id,false,version);
    }
    @DeleteMapping("/{id}/permanent") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @RequestParam(required=false) Long version) {
        orders.delete(id,version);
    }
    @PostMapping("/bulk")
    public BulkResult bulk(@Valid @RequestBody BulkInput input) {
        return bulk.apply(input);
    }
}
