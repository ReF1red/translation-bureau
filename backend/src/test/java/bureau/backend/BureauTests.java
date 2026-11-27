package bureau.backend;

import bureau.backend.domain.*;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.filter.OrderFilter;
import bureau.backend.security.PasswordRules;
import bureau.backend.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:bureau;MODE=PostgreSQL",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop", "BOOTSTRAP_ADMIN_EMAIL=test@bureau.local",
    "BOOTSTRAP_ADMIN_PASSWORD=1234", "JWT_SECRET_BASE64=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
class BureauTests {
    @Autowired OrderService orders;
    @Autowired ClientService clients;

    @Test void contextStarts() { assertNotNull(orders); }

    @Test void newOrderCannotGoStraightToCompleted() {
        var order = new TranslationOrder("TR-TEST");
        assertThrows(IllegalArgumentException.class, () -> order.changeStatus(OrderStatus.COMPLETED));
        order.changeStatus(OrderStatus.IN_PROGRESS);
        order.changeStatus(OrderStatus.COMPLETED);
        assertTrue(order.finished());
    }

    @Test void passwordMustFitBCrypt() {
        assertDoesNotThrow(() -> PasswordRules.check("1234"));
        assertThrows(IllegalArgumentException.class, () -> PasswordRules.check("123"));
        assertThrows(IllegalArgumentException.class, () -> PasswordRules.check("я".repeat(37)));
    }

    @Test @Transactional
    void searchCombinesTextAndUrgency() {
        long client = clients.save(null,new ClientInput("Анна","anna@example.org",null,true)).id();
        for (boolean urgent : new boolean[]{true,false}) {
            orders.create(new OrderInput("TR-" + urgent,client,"Договор","", "ru","en",120,
                    BigDecimal.TEN,OrderStatus.NEW,LocalDate.now().plusDays(2),urgent,Set.of(),null));
        }
        var filter = new OrderFilter("ДОГ",client,null,true,null,null,false,null,null);
        var result = orders.list(filter,Sort.by("id"),0,10);
        assertEquals(1,result.totalElements());
        assertEquals("TR-true",result.content().getFirst().orderNumber());
    }
}
