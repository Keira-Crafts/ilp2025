package uk.ac.ed.acp.cw2.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import uk.ac.ed.acp.cw2.domain.records.MedDispatchRec;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.domain.records.requirements;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;


@AutoConfigureMockMvc
@TestPropertySource(properties = "ilp.service.url=http://localhost:8080")
@SpringBootTest(properties = "ilp.startup-validation.enabled=false")
class R3FlightpathIntegrationTests {

    private static final String ENDPOINT = "/api/v1/calcDeliveryPathAsGeoJson";

    private static final double TOL = 0.00015;
    private static final double EPS = 1e-12;

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockitoBean IlpClient ilpClient;

    @BeforeEach
    void setupIlpMocks() {
        when(ilpClient.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
        when(ilpClient.fetchDronesForServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS);
        when(ilpClient.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
        when(ilpClient.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);
    }

    @Test
    void r3_flightpath_properties_hold_for_single_dispatch() throws Exception {
        // Arrange
        List<MedDispatchRec> dispatches = List.of(TestFixtures.SINGLE_VALID_DISPATCH);
        Position delivery = TestFixtures.SINGLE_VALID_DISPATCH.delivery();

        // Act
        String responseJson =
                mockMvc
                        .perform(
                                post(ENDPOINT)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .accept(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(dispatches)))
                        .andExpect(status().isOk())
                        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                        .andExpect(jsonPath("$.type").value("LineString"))
                        .andExpect(jsonPath("$.coordinates").isArray())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        List<Position> path = parseGeoJsonLineString(responseJson);

        // 1) First coordinate is (within 0.00015) of a service point
        assertThat(isNearAnyServicePoint(path.getFirst(), TOL)).isTrue();

        // 2) Last coordinate is (within 0.00015) of a service point
        assertThat(isNearAnyServicePoint(path.getLast(), TOL)).isTrue();

        // 3) Hover at delivery: two consecutive equal points, near delivery
        assertThat(hasHoverNear(path, delivery, TOL)).isTrue();

        // 4) Moves <= maxMoves (use conservative bound if drone choice isn’t fixed)
        int moves = path.size() - 1;
        assertThat(moves).isLessThanOrEqualTo(minMaxMoves(TestFixtures.REAL_DRONES));

        // 5) No-fly zones: no point inside & no segment crosses boundary
        assertThat(violatesNoFlyZones(path, TestFixtures.MOCK_RESTRICTED_AREAS)).isFalse();
    }

    // ============================================================
    // Parsing
    // ============================================================

    private List<Position> parseGeoJsonLineString(String responseJson) throws Exception {
        JsonNode coordsNode = objectMapper.readTree(responseJson).get("coordinates");
        assertThat(coordsNode).isNotNull();
        assertThat(coordsNode.size()).isGreaterThan(1);

        List<Position> path = new ArrayList<>(coordsNode.size());
        for (JsonNode c : coordsNode) {
            path.add(new Position(c.get(1).asDouble(), c.get(0).asDouble()));
        }
        return path;
    }

    // ============================================================
    // Tolerance helpers (avoid duplicate math)
    // ============================================================

    private static boolean within(double a, double b, double tol) {
        return Math.abs(a - b) <= tol;
    }

    private static boolean within(Position a, Position b, double tol) {
        return within(a.lat(), b.lat(), tol) && within(a.lng(), b.lng(), tol);
    }

    private static boolean sameCoord(Position a, Position b) {
        return within(a, b, EPS);
    }

    private static double round5(double v) {
        return Math.round(v * 100000.0) / 100000.0;
    }

    // ============================================================
    // Service point checks
    // ============================================================

    private static boolean isNearAnyServicePoint(Position p, double tol) {
        return TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS.stream()
                .anyMatch(sp -> within(p, sp.location(), tol));
    }

    // ============================================================
    // Hover at delivery (delivery coordinate appears twice consecutively)
    // ============================================================

    private static boolean hasHoverNear(List<Position> path, Position target, double tol) {
        for (int i = 0; i < path.size() - 1; i++) {
            Position a = path.get(i);
            Position b = path.get(i + 1);
            if (sameCoord(a, b) && within(a, target, tol)) return true;
        }
        return false;
    }

    // ============================================================
    // Moves <= maxMoves bound
    // ============================================================

    private static int minMaxMoves(List<Drone> drones) {
        return drones.stream().mapToInt(d -> d.capability().maxMoves()).min().orElseThrow();
    }

    // ============================================================
    // No-fly zone checks:
    //  - no point inside polygon
    //  - no segment intersects polygon edges
    // ============================================================

    private static boolean violatesNoFlyZones(List<Position> path, List<RestrictedArea> areas) {
        for (RestrictedArea area : areas) {
            List<Position> poly = area.vertices();

            // (A) no point inside polygon
            for (Position p : path) {
                if (pointInPolygon(p, poly)) return true;
            }

            // (B) no segment crosses polygon boundary
            for (int i = 0; i < path.size() - 1; i++) {
                if (segmentIntersectsPolygon(path.get(i), path.get(i + 1), poly)) return true;
            }
        }
        return false;
    }

    // Ray casting. Treat lng as x and lat as y.
    private static boolean pointInPolygon(Position p, List<Position> poly) {
        double x = p.lng();
        double y = p.lat();
        boolean inside = false;

        for (int i = 0, j = poly.size() - 1; i < poly.size(); j = i++) {
            double xi = poly.get(i).lng(), yi = poly.get(i).lat();
            double xj = poly.get(j).lng(), yj = poly.get(j).lat();

            boolean intersect =
                    ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi + 0.0) + xi);
            if (intersect) inside = !inside;
        }
        return inside;
    }

    private static boolean segmentIntersectsPolygon(Position a, Position b, List<Position> poly) {
        for (int i = 0; i < poly.size() - 1; i++) {
            Position c = poly.get(i);
            Position d = poly.get(i + 1);
            if (segmentsIntersect(a, b, c, d)) return true;
        }
        return false;
    }

    private static boolean segmentsIntersect(Position a, Position b, Position c, Position d) {
        double ax = a.lng(), ay = a.lat();
        double bx = b.lng(), by = b.lat();
        double cx = c.lng(), cy = c.lat();
        double dx = d.lng(), dy = d.lat();

        int o1 = orient(ax, ay, bx, by, cx, cy);
        int o2 = orient(ax, ay, bx, by, dx, dy);
        int o3 = orient(cx, cy, dx, dy, ax, ay);
        int o4 = orient(cx, cy, dx, dy, bx, by);

        if (o1 != o2 && o3 != o4) return true;

        // collinear cases
        if (o1 == 0 && onSegment(ax, ay, bx, by, cx, cy)) return true;
        if (o2 == 0 && onSegment(ax, ay, bx, by, dx, dy)) return true;
        if (o3 == 0 && onSegment(cx, cy, dx, dy, ax, ay)) return true;
        if (o4 == 0 && onSegment(cx, cy, dx, dy, bx, by)) return true;

        return false;
    }

    private static int orient(double ax, double ay, double bx, double by, double px, double py) {
        double val = (by - ay) * (px - bx) - (bx - ax) * (py - by);
        if (Math.abs(val) < EPS) return 0;
        return (val > 0) ? 1 : 2;
    }

    private static boolean onSegment(double ax, double ay, double bx, double by, double px, double py) {
        return px <= Math.max(ax, bx) + EPS
                && px + EPS >= Math.min(ax, bx)
                && py <= Math.max(ay, by) + EPS
                && py + EPS >= Math.min(ay, by);
    }
}
