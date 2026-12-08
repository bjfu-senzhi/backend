package edu.bjfu.senzhi.backend.module.workarea.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.workarea.entity.WorkArea;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * M7 地理边界校验。
 *
 * <p>支持 WGS84 圆形、矩形和多边形，矩形复用 Polygon GeoJSON。
 * 校验坐标范围、闭合顶点、非零面积和自交；分区与计划点须落在上级范围内。</p>
 */
public final class GeoBoundarySupport {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final double EARTH_RADIUS_METERS = 6371000.0;
    private static final double EPS = 1e-10;

    private GeoBoundarySupport() {}

    /**
     * 校验并标准化 GeoJSON 多边形。
     *
     * <p>简单理解：前端传来的边界不能直接相信。
     * 本方法检查类型、坐标范围、闭合顶点、面积和自交，
     * 最后返回一个可以直接保存的 Polygon JSON。</p>
     */
    public static String normalizePolygon(String json) {
        JsonNode root = readObject(json, "边界必须是 GeoJSON Polygon");
        if (!"Polygon".equalsIgnoreCase(root.path("type").asText())) {
            throw bad("边界类型必须为 Polygon");
        }
        JsonNode rings = root.path("coordinates");
        if (!rings.isArray() || rings.size() != 1) {
            throw bad("仅支持一个外环，不支持内部孔洞");
        }
        JsonNode ring = rings.get(0);
        if (!ring.isArray() || ring.size() < 4) {
            throw bad("多边形至少需要3个不同顶点并闭合");
        }
        List<double[]> points = new ArrayList<double[]>();
        for (JsonNode node : ring) {
            if (!node.isArray() || node.size() < 2) {
                throw bad("多边形顶点格式应为 [longitude, latitude]");
            }
            double lng = node.get(0).asDouble();
            double lat = node.get(1).asDouble();
            validateCoordinate(lng, lat);
            points.add(new double[]{lng, lat});
        }
        if (!samePoint(points.get(0), points.get(points.size() - 1))) {
            points.add(new double[]{points.get(0)[0], points.get(0)[1]});
        }
        List<double[]> unique = new ArrayList<double[]>(points.subList(0, points.size() - 1));
        if (unique.size() < 3) {
            throw bad("多边形至少需要3个不同顶点");
        }
        if (Math.abs(signedArea(points)) < EPS) {
            throw bad("多边形面积必须大于0");
        }
        if (hasSelfIntersection(points)) {
            throw bad("多边形边界存在自交");
        }
        ArrayNode normalizedRing = JSON.createArrayNode();
        for (double[] point : points) {
            ArrayNode pair = JSON.createArrayNode();
            pair.add(point[0]);
            pair.add(point[1]);
            normalizedRing.add(pair);
        }
        ArrayNode coordinates = JSON.createArrayNode();
        coordinates.add(normalizedRing);
        com.fasterxml.jackson.databind.node.ObjectNode normalized = JSON.createObjectNode();
        normalized.put("type", "Polygon");
        normalized.set("coordinates", coordinates);
        return normalized.toString();
    }

    public static String normalizeLineString(String json) {
        JsonNode root = readObject(json, "样线必须是 GeoJSON LineString");
        if (!"LineString".equalsIgnoreCase(root.path("type").asText())) {
            throw bad("样线类型必须为 LineString");
        }
        JsonNode coordinates = root.path("coordinates");
        if (!coordinates.isArray() || coordinates.size() < 2) {
            throw bad("样线至少需要2个坐标点");
        }
        for (JsonNode node : coordinates) {
            if (!node.isArray() || node.size() < 2) {
                throw bad("样线坐标格式应为 [longitude, latitude]");
            }
            validateCoordinate(node.get(0).asDouble(), node.get(1).asDouble());
        }
        return withNormalizedLineCoordinates(root, coordinates);
    }

    public static BigDecimal[] polygonCentroid(String json) {
        String normalized = normalizePolygon(json);
        List<double[]> ring = polygonPoints(readObject(normalized, "边界格式错误"));
        double areaFactor = 0.0;
        double cx = 0.0;
        double cy = 0.0;
        for (int i = 0; i < ring.size() - 1; i++) {
            double[] p1 = ring.get(i);
            double[] p2 = ring.get(i + 1);
            double cross = p1[0] * p2[1] - p2[0] * p1[1];
            areaFactor += cross;
            cx += (p1[0] + p2[0]) * cross;
            cy += (p1[1] + p2[1]) * cross;
        }
        if (Math.abs(areaFactor) < EPS) {
            throw bad("无法计算多边形中心");
        }
        return new BigDecimal[]{
                scale6(cx / (3.0 * areaFactor)),
                scale6(cy / (3.0 * areaFactor))
        };
    }

    public static GeoShape shape(WorkArea area) {
        if (area == null) {
            throw bad("区域不存在");
        }
        if ("CIRCLE".equalsIgnoreCase(area.getAreaType())) {
            double lng = toDouble(area.getCenterLng(), "圆形区域中心经度不能为空");
            double lat = toDouble(area.getCenterLat(), "圆形区域中心纬度不能为空");
            double radius = toDouble(area.getRadiusM(), "圆形区域半径不能为空");
            validateCoordinate(lng, lat);
            if (radius < 1.0 || radius > 100000.0) {
                throw bad("圆形区域半径必须在1至100000米之间");
            }
            return GeoShape.circle(lng, lat, radius);
        }
        return GeoShape.polygon(polygonPoints(readObject(area.getBoundaryJson(), "区域边界不能为空")));
    }

    /** 判断 inner 是否完全位于 outer 内，例如分区是否位于父作业区内。 */
    public static boolean contains(WorkArea outer, WorkArea inner) {
        return shape(outer).contains(shape(inner));
    }

    /** 判断两个区域是否重叠。 */
    public static boolean overlaps(WorkArea first, WorkArea second) {
        return shape(first).overlaps(shape(second));
    }

    /** 判断一个 WGS84 点是否在区域内，例如计划点是否越界。 */
    public static boolean containsPoint(WorkArea area, BigDecimal lng, BigDecimal lat) {
        return shape(area).containsPoint(
                toDouble(lng, "经度不能为空"), toDouble(lat, "纬度不能为空"));
    }

    public static boolean lineInside(String lineJson, WorkArea area) {
        JsonNode root = readObject(normalizeLineString(lineJson), "样线格式错误");
        JsonNode coordinates = root.path("coordinates");
        GeoShape container = shape(area);
        double[] previous = null;
        for (JsonNode node : coordinates) {
            double[] current = new double[]{node.get(0).asDouble(), node.get(1).asDouble()};
            if (!container.containsPoint(current[0], current[1])) {
                return false;
            }
            if (previous != null) {
                for (int i = 1; i < 10; i++) {
                    double ratio = i / 10.0;
                    if (!container.containsPoint(
                            previous[0] + (current[0] - previous[0]) * ratio,
                            previous[1] + (current[1] - previous[1]) * ratio)) {
                        return false;
                    }
                }
            }
            previous = current;
        }
        return true;
    }

    public static void validateCoordinate(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) {
            throw bad("经度和纬度不能为空");
        }
        validateCoordinate(lng.doubleValue(), lat.doubleValue());
    }

    public static void validateCoordinate(double lng, double lat) {
        if (Double.isNaN(lng) || Double.isInfinite(lng) || lng < -180.0 || lng > 180.0) {
            throw bad("经度必须在-180至180之间");
        }
        if (Double.isNaN(lat) || Double.isInfinite(lat) || lat < -90.0 || lat > 90.0) {
            throw bad("纬度必须在-90至90之间");
        }
    }

    public static BigDecimal scale6(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale6(double value) {
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP);
    }

    private static List<double[]> polygonPoints(JsonNode root) {
        JsonNode ring = root.path("coordinates").path(0);
        List<double[]> points = new ArrayList<double[]>();
        for (JsonNode node : ring) {
            points.add(new double[]{node.get(0).asDouble(), node.get(1).asDouble()});
        }
        return points;
    }

    private static boolean hasSelfIntersection(List<double[]> ring) {
        int segmentCount = ring.size() - 1;
        for (int i = 0; i < segmentCount; i++) {
            for (int j = i + 1; j < segmentCount; j++) {
                if (j == i + 1 || (i == 0 && j == segmentCount - 1)) {
                    continue;
                }
                if (segmentsIntersect(
                        ring.get(i), ring.get(i + 1),
                        ring.get(j), ring.get(j + 1))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double signedArea(List<double[]> ring) {
        double area = 0.0;
        for (int i = 0; i < ring.size() - 1; i++) {
            double[] p1 = ring.get(i);
            double[] p2 = ring.get(i + 1);
            area += p1[0] * p2[1] - p2[0] * p1[1];
        }
        return area / 2.0;
    }

    private static boolean pointInPolygon(double lng, double lat, List<double[]> ring,
                                          boolean boundaryCounts) {
        if (pointOnPolygonBoundary(lng, lat, ring)) {
            return boundaryCounts;
        }
        boolean inside = false;
        for (int i = 0, j = ring.size() - 2; i < ring.size() - 1; j = i++) {
            double[] pi = ring.get(i);
            double[] pj = ring.get(j);
            boolean crosses = ((pi[1] > lat) != (pj[1] > lat))
                    && (lng < (pj[0] - pi[0]) * (lat - pi[1])
                    / (pj[1] - pi[1] + 1e-20) + pi[0]);
            if (crosses) {
                inside = !inside;
            }
        }
        return inside;
    }

    private static boolean pointOnPolygonBoundary(double lng, double lat,
                                                  List<double[]> ring) {
        double[] point = new double[]{lng, lat};
        for (int i = 0; i < ring.size() - 1; i++) {
            if (Math.abs(orientation(ring.get(i), ring.get(i + 1), point)) <= EPS
                    && onSegment(ring.get(i), ring.get(i + 1), point)) {
                return true;
            }
        }
        return false;
    }

    private static boolean segmentsIntersect(double[] a, double[] b,
                                             double[] c, double[] d) {
        double o1 = orientation(a, b, c);
        double o2 = orientation(a, b, d);
        double o3 = orientation(c, d, a);
        double o4 = orientation(c, d, b);
        if (((o1 > EPS && o2 < -EPS) || (o1 < -EPS && o2 > EPS))
                && ((o3 > EPS && o4 < -EPS) || (o3 < -EPS && o4 > EPS))) {
            return true;
        }
        return Math.abs(o1) <= EPS && onSegment(a, b, c)
                || Math.abs(o2) <= EPS && onSegment(a, b, d)
                || Math.abs(o3) <= EPS && onSegment(c, d, a)
                || Math.abs(o4) <= EPS && onSegment(c, d, b);
    }

    private static double orientation(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    private static boolean onSegment(double[] a, double[] b, double[] p) {
        return p[0] >= Math.min(a[0], b[0]) - EPS
                && p[0] <= Math.max(a[0], b[0]) + EPS
                && p[1] >= Math.min(a[1], b[1]) - EPS
                && p[1] <= Math.max(a[1], b[1]) + EPS;
    }

    private static boolean samePoint(double[] first, double[] second) {
        return Math.abs(first[0] - second[0]) <= EPS
                && Math.abs(first[1] - second[1]) <= EPS;
    }

    private static JsonNode readObject(String json, String message) {
        if (json == null || json.trim().isEmpty()) {
            throw bad(message);
        }
        try {
            JsonNode root = JSON.readTree(json);
            if (root == null || !root.isObject()) {
                throw bad(message);
            }
            return root;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw bad(message);
        }
    }

    private static String withNormalizedLineCoordinates(JsonNode root, JsonNode coordinates) {
        com.fasterxml.jackson.databind.node.ObjectNode normalized = JSON.createObjectNode();
        normalized.put("type", "LineString");
        normalized.set("coordinates", coordinates);
        if (root.has("properties")) {
            normalized.set("properties", root.get("properties"));
        }
        return normalized.toString();
    }

    private static double toDouble(BigDecimal value, String message) {
        if (value == null) {
            throw bad(message);
        }
        return value.doubleValue();
    }

    private static BizException bad(String message) {
        return new BizException(ErrorCode.BAD_REQUEST, message);
    }

    /** 便于任务模块复用、不暴露几何库依赖的轻量形状。 */
    public static final class GeoShape {
        private final boolean circle;
        private final List<double[]> polygon;
        private final double centerLng;
        private final double centerLat;
        private final double radiusM;

        private GeoShape(boolean circle, List<double[]> polygon,
                         double centerLng, double centerLat, double radiusM) {
            this.circle = circle;
            this.polygon = polygon;
            this.centerLng = centerLng;
            this.centerLat = centerLat;
            this.radiusM = radiusM;
        }

        static GeoShape circle(double lng, double lat, double radius) {
            return new GeoShape(true, Collections.<double[]>emptyList(), lng, lat, radius);
        }

        static GeoShape polygon(List<double[]> points) {
            return new GeoShape(false,
                    Collections.unmodifiableList(new ArrayList<double[]>(points)),
                    0.0, 0.0, 0.0);
        }

        boolean containsPoint(double lng, double lat) {
            return containsPoint(lng, lat, true);
        }

        boolean containsPoint(double lng, double lat, boolean boundaryCounts) {
            if (circle) {
                double distance = distanceMeters(centerLat, centerLng, lat, lng);
                return boundaryCounts ? distance <= radiusM : distance < radiusM - 1e-6;
            }
            return pointInPolygon(lng, lat, polygon, boundaryCounts);
        }

        boolean contains(GeoShape child) {
            if (!child.circle) {
                for (int i = 0; i < child.polygon.size() - 1; i++) {
                    double[] first = child.polygon.get(i);
                    double[] second = child.polygon.get(i + 1);
                    if (!containsPoint(first[0], first[1])) {
                        return false;
                    }
                    for (int sample = 1; sample <= 5; sample++) {
                        double ratio = sample / 6.0;
                        if (!containsPoint(
                                first[0] + (second[0] - first[0]) * ratio,
                                first[1] + (second[1] - first[1]) * ratio)) {
                            return false;
                        }
                    }
                }
                return true;
            }
            if (!containsPoint(child.centerLng, child.centerLat)) {
                return false;
            }
            for (int i = 0; i < 32; i++) {
                double angle = Math.PI * 2.0 * i / 32.0;
                double latOffset = Math.toDegrees(
                        child.radiusM * Math.sin(angle) / EARTH_RADIUS_METERS);
                double lngOffset = Math.toDegrees(
                        child.radiusM * Math.cos(angle)
                                / (EARTH_RADIUS_METERS * Math.cos(Math.toRadians(child.centerLat)) + 1e-20));
                if (!containsPoint(child.centerLng + lngOffset, child.centerLat + latOffset)) {
                    return false;
                }
            }
            return true;
        }

        boolean overlaps(GeoShape other) {
            List<double[]> first = samples(this);
            List<double[]> second = samples(other);
            for (double[] point : first) {
                if (other.containsPoint(point[0], point[1], false)) {
                    return true;
                }
            }
            for (double[] point : second) {
                if (containsPoint(point[0], point[1], false)) {
                    return true;
                }
            }
            return false;
        }

        private static List<double[]> samples(GeoShape shape) {
            List<double[]> points = new ArrayList<double[]>();
            if (shape.circle) {
                points.add(new double[]{shape.centerLng, shape.centerLat});
                for (int i = 0; i < 36; i++) {
                    double angle = Math.PI * 2.0 * i / 36.0;
                    double latOffset = Math.toDegrees(
                            shape.radiusM * Math.sin(angle) / EARTH_RADIUS_METERS);
                    double lngOffset = Math.toDegrees(
                            shape.radiusM * Math.cos(angle)
                                    / (EARTH_RADIUS_METERS
                                    * Math.cos(Math.toRadians(shape.centerLat)) + 1e-20));
                    points.add(new double[]{
                            shape.centerLng + lngOffset,
                            shape.centerLat + latOffset
                    });
                }
            } else {
                points.addAll(shape.polygon);
            }
            return points;
        }
    }

    private static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double latDistance = Math.toRadians(lat2 - lat1);
        double lngDistance = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(latDistance / 2.0), 2.0)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(lngDistance / 2.0), 2.0);
        a = Math.min(1.0, Math.max(0.0, a));
        return EARTH_RADIUS_METERS * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }
}
