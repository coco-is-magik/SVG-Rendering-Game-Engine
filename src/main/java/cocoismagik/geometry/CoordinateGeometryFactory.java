package cocoismagik.geometry;

import org.locationtech.jts.geom.*;

public class CoordinateGeometryFactory {

    private CoordinateGeometryFactory() {}

    private static final GeometryFactory GEOM_FACTORY = new GeometryFactory();

    /**
     * Converts an array of coordinates into a JTS Polygon, ensuring the ring
     * is closed if necessary. The input array should contain at least three 
     * points (six coordinates) to form a valid polygon.
     *
     * If the polygon is not closed, the method will automatically close it
     * by appending the first point to the end of the array.
     *
     * @param coords The array of coordinates representing the polygon vertices.
     * @return A JTS Polygon object if the input is valid, otherwise null.
     */
    public static Geometry polygonFromCoords(float[] coords) {
        if (coords.length < 6) return null; // need at least 3 points
        // Optionally ensure closure:
        if (coords[0] != coords[coords.length - 2] ||
            coords[1] != coords[coords.length - 1]) {
            // close the ring
            // The reason we do this is because the JTS Polygon constructor
            // does not automatically close the ring. Therefore, we must
            // manually check if the ring is closed and close it if necessary.
            // We do this by appending the first point to the end of the array,
            // which effectively closes the ring.
            float[] closed = new float[coords.length + 2];
            System.arraycopy(coords, 0, closed, 0, coords.length);
            closed[closed.length - 2] = coords[0];
            closed[closed.length - 1] = coords[1];
            coords = closed;
        }

        // Convert the array of floats into an array of Coordinate objects
        Coordinate[] cArray = new Coordinate[coords.length / 2];
        for (int i = 0; i < coords.length; i += 2) {
            cArray[i/2] = new Coordinate(coords[i], coords[i+1]);
        }
        // Create a LinearRing from the array of Coordinate objects
        LinearRing shell = GEOM_FACTORY.createLinearRing(cArray);
        // Could do more logic if shape had holes. Usually not for a single shape.
        // Create a Polygon from the LinearRing
        Polygon p;
        try {
            p = GEOM_FACTORY.createPolygon(shell);
        } catch (Exception e) {
            // If there is an exception, return null
            return null;
        }
        // Return the Polygon object
        return p;
    }

    /**
     * Converts an array of coordinates into a JTS LineString.
     * The input array should contain at least two points (four coordinates)
     * to form a valid line.
     *
     * @param coords The array of coordinates representing the line vertices.
     * @return A JTS LineString object if the input is valid, otherwise null.
     */
    public static LineString lineStringFromCoords(float[] coords) {
        if (coords.length < 4) return null;
        Coordinate[] cArray = new Coordinate[coords.length / 2];
        for (int i = 0; i < coords.length; i += 2) {
            // Create a Coordinate object from each pair of floats in the input array
            cArray[i/2] = new Coordinate(coords[i], coords[i+1]);
        }
        // Create a LineString from the Coordinate array
        return GEOM_FACTORY.createLineString(cArray);
    }
    
}
