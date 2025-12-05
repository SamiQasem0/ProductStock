package test;

import main.ProductStock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;

@DisplayName("ProductStock Test Suite")
@Tag("regression")
public class ProductStockTest {

    static ProductStock shared;

    @BeforeAll
    static void initAll() {
        shared = new ProductStock("A", "L", 10, 2, 100);
    }

    @BeforeEach
    void init() {
        shared = new ProductStock("A", "L", 10, 2, 100);
    }

    @AfterEach
    void afterEach() { }

    @AfterAll
    static void afterAll() { }

    @Test
    @Tag("sanity")
    @DisplayName("Valid constructor params")
    void constructorValid() {
        ProductStock p = new ProductStock("P", "X", 5, 1, 20);
        assertAll(
                () -> assertEquals("P", p.getProductId()),
                () -> assertEquals("X", p.getLocation()),
                () -> assertEquals(5, p.getOnHand()),
                () -> assertEquals(1, p.getReorderThreshold()),
                () -> assertEquals(20, p.getMaxCapacity()),
                () -> assertEquals(0, p.getReserved())
        );
    }

    @Test
    @DisplayName("Invalid constructor params throw")
    void constructorInvalid() {
        assertThrows(IllegalArgumentException.class, () -> new ProductStock("", "L", 1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProductStock("A", null, 1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProductStock("A", "L", -1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProductStock("A", "L", 5, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProductStock("A", "L", 15, 0, 10));
    }

    @Nested
    @DisplayName("When adding stock")
    class AddStockTests {

        @Test
        @DisplayName("Normal add")
        void addNormal() {
            shared.addStock(5);
            assertEquals(15, shared.getOnHand());
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 2, 3})
        @DisplayName("Multiple valid add amounts")
        void addParam(int v) {
            ProductStock p = new ProductStock("Z", "L", 0, 0, 20);
            p.addStock(v);
            assertEquals(v, p.getOnHand());
        }

        @Test
        @DisplayName("Add beyond capacity throws")
        void addBeyond() {
            ProductStock p = new ProductStock("P", "L", 90, 0, 100);
            assertThrows(IllegalStateException.class, () -> p.addStock(20));
        }

        @Test
        @DisplayName("Add invalid amount throws")
        void addInvalid() {
            assertThrows(IllegalArgumentException.class, () -> shared.addStock(0));
            assertThrows(IllegalArgumentException.class, () -> shared.addStock(-1));
        }
    }

    @Test
    @DisplayName("Reserve, release, ship flow")
    void reserveReleaseShip() {
        ProductStock p = new ProductStock("A", "L", 20, 2, 100);
        p.reserve(5);
        assertEquals(5, p.getReserved());
        assertEquals(15, p.getAvailable());
        p.releaseReservation(3);
        assertEquals(2, p.getReserved());
        p.shipReserved(2);
        assertEquals(18, p.getOnHand());
        assertEquals(0, p.getReserved());
    }

    @Test
    @DisplayName("removeDamaged updates onHand and reserved if needed")
    void removeDamagedAdjustsReserved() {
        ProductStock p = new ProductStock("A", "L", 10, 2, 100);
        p.reserve(5);
        p.removeDamaged(8);
        assertEquals(2, p.getOnHand());
        assertEquals(2, p.getReserved());
    }

    @Test
    @DisplayName("isReorderNeeded logic")
    void reorderLogic() {
        ProductStock p = new ProductStock("A", "L", 10, 5, 100);
        p.reserve(6);
        p.updateReorderThreshold(6);
        assertTrue(p.isReorderNeeded());

        ProductStock q = new ProductStock("B", "L", 20, 5, 100);
        q.reserve(5);
        q.updateReorderThreshold(5);
        assertFalse(q.isReorderNeeded());
    }

    @Test
    @DisplayName("Timeout example")
    @Timeout(1)
    void timeoutTest() {
        assertTimeoutPreemptively(Duration.ofMillis(500), () -> Thread.sleep(10));
    }
    @Test
    @DisplayName("changeLocation updates location")
    void changeLocationTest() {
        ProductStock p = new ProductStock("A", "L1", 10, 2, 50);
        p.changeLocation("L2");
        assertEquals("L2", p.getLocation());
    }

    @Test
    @DisplayName("updateReorderThreshold normal + boundary + errors")
    void updateReorderThresholdTest() {
        ProductStock p = new ProductStock("A", "L", 20, 5, 50);

        p.updateReorderThreshold(30);
        assertEquals(30, p.getReorderThreshold());

        assertThrows(IllegalArgumentException.class, () -> p.updateReorderThreshold(100));
        assertThrows(IllegalArgumentException.class, () -> p.updateReorderThreshold(-1));
    }

    @Test
    @DisplayName("updateMaxCapacity normal + error")
    void updateMaxCapacityTest() {
        ProductStock p = new ProductStock("A", "L", 20, 5, 50);

        p.updateMaxCapacity(30);
        assertEquals(30, p.getMaxCapacity());

        assertThrows(IllegalStateException.class, () -> p.updateMaxCapacity(10));
    }
    
    @Test
    @DisplayName("Reserve invalid cases")
    void reserveInvalidTest() {
        ProductStock p = new ProductStock("A", "L", 10, 2, 50);

        assertThrows(IllegalArgumentException.class, () -> p.reserve(0));
        assertThrows(IllegalArgumentException.class, () -> p.reserve(-1));

        assertThrows(IllegalStateException.class, () -> p.reserve(20));
    }

    @Test
    @DisplayName("Release reservation invalid cases")
    void releaseInvalidTest() {
        ProductStock p = new ProductStock("A", "L", 10, 2, 50);
        p.reserve(5);

        assertThrows(IllegalArgumentException.class, () -> p.releaseReservation(0));
        assertThrows(IllegalArgumentException.class, () -> p.releaseReservation(-1));

        // > reserved
        assertThrows(IllegalStateException.class, () -> p.releaseReservation(10));
    }

    @Test
    @DisplayName("Ship reserved invalid cases")
    void shipInvalidTest() {
        ProductStock p = new ProductStock("A", "L", 10, 2, 50);
        p.reserve(5);

        assertThrows(IllegalArgumentException.class, () -> p.shipReserved(0));
        assertThrows(IllegalArgumentException.class, () -> p.shipReserved(-1));

        // > reserved
        assertThrows(IllegalStateException.class, () -> p.shipReserved(10));
    }

    @Test
    @DisplayName("removeDamaged invalid cases")
    void damagedInvalidTest() {
        ProductStock p = new ProductStock("A", "L", 10, 2, 50);

        assertThrows(IllegalArgumentException.class, () -> p.removeDamaged(0));
        assertThrows(IllegalArgumentException.class, () -> p.removeDamaged(-1));

        // > onHand
        assertThrows(IllegalStateException.class, () -> p.removeDamaged(20));
    }

    
    
    @Disabled("Future feature")
    @Test
    void futureFeature() { }
}
