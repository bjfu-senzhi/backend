package edu.bjfu.senzhi.backend.module.workarea.support;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.module.workarea.entity.WorkArea;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoBoundarySupportTest {

    @Test
    void polygonIsClosedAndCentroidIsCalculated() {
        String normalized = GeoBoundarySupport.normalizePolygon(
                "{\"type\":\"Polygon\",\"coordinates\":[[[116,40],[117,40],[117,41],[116,41]]]}");
        BigDecimal[] center = GeoBoundarySupport.polygonCentroid(normalized);

        assertTrue(normalized.contains("116.0,40.0"));
        assertEquals(0, new BigDecimal("116.5").compareTo(center[0]));
        assertEquals(0, new BigDecimal("40.5").compareTo(center[1]));
    }

    @Test
    void selfIntersectionAndInvalidCoordinateAreRejected() {
        assertThrows(BizException.class, () -> GeoBoundarySupport.normalizePolygon(
                "{\"type\":\"Polygon\",\"coordinates\":[[[116,40],[117,41],[116,41],[117,40],[116,40]]]}"));
        assertThrows(BizException.class, () -> GeoBoundarySupport.validateCoordinate(
                new BigDecimal("181"), new BigDecimal("40")));
    }

    @Test
    void childAreaAndLineMustStayInsideParent() {
        WorkArea parent = polygon("116.34,39.99", "116.36,39.99",
                "116.36,40.01", "116.34,40.01");
        WorkArea child = polygon("116.34,39.99", "116.35,39.99",
                "116.35,40.00", "116.34,40.00");
        WorkArea outside = polygon("116.37,39.99", "116.38,39.99",
                "116.38,40.00", "116.37,40.00");

        assertTrue(GeoBoundarySupport.contains(parent, child));
        assertFalse(GeoBoundarySupport.contains(parent, outside));
        assertFalse(GeoBoundarySupport.overlaps(child, outside));
        assertTrue(GeoBoundarySupport.lineInside(
                "{\"type\":\"LineString\",\"coordinates\":[[116.345,39.995],[116.355,40.005]]}",
                parent));
        assertFalse(GeoBoundarySupport.lineInside(
                "{\"type\":\"LineString\",\"coordinates\":[[116.345,39.995],[116.37,40.005]]}",
                parent));
    }

    @Test
    void adjacentAreasTouchingAtBoundaryAreNotTreatedAsOverlapping() {
        WorkArea left = polygon("116.34,39.99", "116.35,39.99",
                "116.35,40.00", "116.34,40.00");
        WorkArea right = polygon("116.35,39.99", "116.36,39.99",
                "116.36,40.00", "116.35,40.00");
        WorkArea overlap = polygon("116.349,39.995", "116.351,39.995",
                "116.351,40.001", "116.349,40.001");

        assertFalse(GeoBoundarySupport.overlaps(left, right));
        assertTrue(GeoBoundarySupport.overlaps(left, overlap));
    }

    @Test
    void circleUsesHaversineDistanceAndRectanglesCanContainIt() {
        WorkArea circle = new WorkArea();
        circle.setAreaType("CIRCLE");
        circle.setCenterLng(new BigDecimal("116.35"));
        circle.setCenterLat(new BigDecimal("40.00"));
        circle.setRadiusM(new BigDecimal("100"));
        WorkArea parent = polygon("116.34,39.99", "116.36,39.99",
                "116.36,40.01", "116.34,40.01");

        assertTrue(GeoBoundarySupport.containsPoint(
                circle, new BigDecimal("116.3505"), new BigDecimal("40.0005")));
        assertFalse(GeoBoundarySupport.containsPoint(
                circle, new BigDecimal("116.36"), new BigDecimal("40.00")));
        assertTrue(GeoBoundarySupport.contains(parent, circle));
    }

    private WorkArea polygon(String... points) {
        StringBuilder coordinates = new StringBuilder("[");
        for (String point : points) {
            if (coordinates.length() > 1) {
                coordinates.append(',');
            }
            coordinates.append('[').append(point).append(']');
        }
        coordinates.append(",[")
                .append(points[0].replace(',', ','))
                .append("]]");
        WorkArea area = new WorkArea();
        area.setAreaType("POLYGON");
        area.setBoundaryJson("{\"type\":\"Polygon\",\"coordinates\":["
                + coordinates + "]}");
        return area;
    }
}
