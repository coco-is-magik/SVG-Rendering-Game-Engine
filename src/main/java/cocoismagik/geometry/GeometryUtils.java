package cocoismagik.geometry;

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
    
}
