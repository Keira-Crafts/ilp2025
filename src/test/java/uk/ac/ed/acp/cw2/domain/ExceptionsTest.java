package uk.ac.ed.acp.cw2.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.ed.acp.cw2.domain.exceptions.PolygonIsInvalidException;
import uk.ac.ed.acp.cw2.domain.exceptions.StrictDoubleException;

public class ExceptionsTest {
    private static final String REGION_ENCLOSED_MESSAGE_PREFIX = "Polygon is invalid";
    private static final String STRICT_DOUBLE_MESSAGE = "Expected numeric value, got a string value";

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 1200})
    void testPolygonIsInvalidExceptionMessages() {
        PolygonIsInvalidException ex = new PolygonIsInvalidException();
        assertNotNull(ex);
        assertEquals(REGION_ENCLOSED_MESSAGE_PREFIX, ex.getMessage());

        RuntimeException thrown =
                assertThrows(
                        PolygonIsInvalidException.class,
                        () -> {
                            throw new PolygonIsInvalidException();
                        });
        assertEquals(REGION_ENCLOSED_MESSAGE_PREFIX, thrown.getMessage());
    }

    @Test
    void testStrictDoubleExceptionMessages() {
        StrictDoubleException ex = new StrictDoubleException();
        assertNotNull(ex);
        assertEquals(STRICT_DOUBLE_MESSAGE, ex.getMessage());
        RuntimeException thrown =
                assertThrows(
                        StrictDoubleException.class,
                        () -> {
                            throw new StrictDoubleException();
                        });
        assertEquals(STRICT_DOUBLE_MESSAGE, thrown.getMessage());
    }
}
