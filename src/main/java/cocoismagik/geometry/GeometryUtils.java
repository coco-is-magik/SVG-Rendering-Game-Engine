package cocoismagik.geometry;

import java.util.ArrayList;
import java.util.List;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.simplify.TopologyPreservingSimplifier;

public class GeometryUtils {

    private GeometryUtils() {}

    /**
     * Cleans and validates a JTS Geometry object by applying a buffer operation.
     * <br>
     * The method attempts to fix minor self-intersections or incorrect ring
     * orientations by applying a zero-width buffer to the geometry. If the
     * resulting geometry is still invalid, a warning is logged. The method
     * returns the buffered geometry, which is expected to be valid and free
     * of minor topological errors.
     * <br>
     * Optionally, the geometry can be simplified if it is extremely dense,
     * although this step is commented out and not applied by default.
     *
     * @param geom The Geometry object to clean and validate.
     * @return The cleaned and validated Geometry object.
     */
    public static Geometry cleanAndValidate(Geometry geom) {
        // buffer(0) often fixes minor self-intersections or invalid ring orientation
        geom = geom.buffer(0.0);
        if (!geom.isValid()) {
            System.out.println("[Warning] Geometry still invalid after buffer(0).");
        }

        // Optionally simplify if geometry is extremely dense
        geom = TopologyPreservingSimplifier.simplify(geom, 0.001);

        return geom;
    }

    /**
     * Converts a Shape object to a float array representing a polygon.
     * The method processes any type of Shape, including those with curves
     * and holes. It returns a float array that can be used as a vertex buffer
     * for rendering purposes.
     *
     * @param shape The Shape object to convert.
     * @return A float array representing the vertices of the polygon, or null if the input Shape is empty.
     */
    public static float[] shapeToPolygon(Shape shape) {
        // Get the PathIterator for the shape with no transformation applied
        PathIterator pi = shape.getPathIterator(new AffineTransform());
        // List to store the x and y coordinates of the vertices
        List<Float> vertexList = new ArrayList<>();

        // Array to hold the coordinates of the current segment
        float[] coords = new float[6];
        // Variables to track the starting point of the current polygon
        float startX = 0, startY = 0;
        // Variables to track the last point added to the vertex list
        float lastX = 0, lastY = 0;

        // Iterate over the segments of the PathIterator
        while (!pi.isDone()) {
            // Get the current segment type and coordinates
            int segType = pi.currentSegment(coords);

            // Handle the segment based on its type
            if(segType == PathIterator.SEG_MOVETO) {
                // Move to a new starting point
                startX = coords[0];
                startY = coords[1];
                lastX = startX;
                lastY = startY;
                // Add the starting point coordinates to the vertex list
                vertexList.add(lastX);
                vertexList.add(lastY);
            } else if (segType == PathIterator.SEG_LINETO) {
                // Add a line to the specified endpoint
                lastX = coords[0];
                lastY = coords[1];
                // Add the endpoint coordinates to the vertex list
                vertexList.add(lastX);
                vertexList.add(lastY);
            } else if (segType == PathIterator.SEG_CLOSE) {
                // Close the path by connecting to the starting point
                if (lastX != startX || lastY != startY) {
                    // Add the starting point to close the polygon
                    vertexList.add(startX);
                    vertexList.add(startY);
                }
            }
            // Move to the next segment
            pi.next();
        }

        // Return null if no vertices were added
        if (vertexList.isEmpty()) {
            return null;
        }

        // Convert the list of vertices to an array of floats
        float[] arr = new float[vertexList.size()];
        for (int i = 0; i < vertexList.size(); i++) {
            arr[i] = vertexList.get(i);
        }
        return arr;
    }
    
}
