package bureau.backend.controller;

import bureau.backend.dto.AuthDtos.Profile;
import bureau.backend.dto.CsvDtos.*;
import bureau.backend.filter.OrderFilter;
import bureau.backend.service.OrderCsvService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name="bearer")
public class OrderCsvController {
    private final OrderCsvService csv;
    public OrderCsvController(OrderCsvService csv) { this.csv = csv; }

    @GetMapping(value="/export", produces="text/csv;charset=UTF-8")
    public ResponseEntity<String> export(@ParameterObject @ModelAttribute OrderFilter filter,
                         @RequestParam(defaultValue="createdAt") String sort,
                         @RequestParam(defaultValue="DESC") Sort.Direction direction) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=orders.csv")
                .body(csv.exportOrders(filter,OrderFilter.sorting(sort,direction)));
    }
    @PostMapping(value="/import/preview", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Preview preview(@RequestPart("file") MultipartFile file, @RequestParam Mode mode,
                           @AuthenticationPrincipal Profile user) {
        return csv.preview(file,mode,user.id());
    }
    @PostMapping("/import/apply")
    public Applied apply(@Valid @RequestBody Apply body, @AuthenticationPrincipal Profile user) {
        return csv.apply(body.previewId(),user.id());
    }
}
