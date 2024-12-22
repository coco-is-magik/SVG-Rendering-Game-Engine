package cocoismagik.fileops;

import cocoismagik.datastructures.ColoredMesh;
import cocoismagik.geometry.CoordinateGeometryFactory;
import cocoismagik.geometry.GeometryUtils;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.ShapeElement;
import earcut4j.*;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.List;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.operation.buffer.BufferOp;
import org.locationtech.jts.operation.buffer.BufferParameters;

public class MeshConverter {

    private MeshConverter(){}
    
    /**
     * Converts an SVG diagram to a list of meshes.<br>
     * <br>
     * The following features are supported:<br>
     * <ul>
     *   <li>Filled shapes (polygons)</li>
     *   <li>Stroked shapes (lines)</li>
     *   <li>Optionally simplifies and validates the resulting polygons</li>
     * </ul>
     * The following features are NOT supported:<br>
     * <ul>
     *   <li>Text</li>
     *   <li>Gradients</li>
     *   <li>Patterns</li>
     *   <li>Images</li>
     *   <li>Paths with curves</li>
     *   <li>Paths with Bezier curves</li>
     *   <li>etc.</li>
     * </ul>
     * This should only be run once per SVGDiagram.
     * @param diagram The SVG diagram to convert
     * @return The list of meshes, or an empty list if no meshes were created
     * @throws Exception If there is an issue with the SVG diagram
     */
    public static List<ColoredMesh> convertDiagramToMeshes(SVGDiagram diagram) throws Exception {
        List<ColoredMesh> meshList = new ArrayList<>(); // Initialize list to store the resulting meshes

        SVGElement root = diagram.getRoot(); // Get the root element of the SVG diagram
        if (root == null) {
            return meshList; // Return empty list if the root is null
        }

        List<SVGElement> allElements = SVGUtils.getAllElements(root); // Retrieve all SVG elements recursively

        // To avoid excessive embedding I am following style like this:
        // if (statement){
        //     continue;
        // }
        // //.. stuff
        //
        // instead of usual:
        // if (statement){
        //     //.. stuff
        // }

        // Iterate through each element in the SVG
        for (SVGElement elem : allElements) {
            if (!(elem instanceof ShapeElement)) {
                continue;
            }
            ShapeElement shapeElem = (ShapeElement) elem;
            Shape awtShape = shapeElem.getShape(); // Get the AWT shape from the SVG shape element
            if (awtShape == null) {
                continue;
            }
            // Retrieve fill and stroke colors and stroke width
            Color fillColor = SVGUtils.getColor(shapeElem, SVGUtils.FILL_ATTR);
            Color strokeColor = SVGUtils.getColor(shapeElem, SVGUtils.STROKE_ATTR);
            float strokeWidth = SVGUtils.getStrokeWidth(shapeElem);
            float[] coords = shapeToPolygon(awtShape); // Convert shape to polygon coordinates

            if (fillColor != null) { // Process filled shapes
                if (coords == null || coords.length < 6){
                    continue;
                }

                Geometry geom = CoordinateGeometryFactory.polygonFromCoords(coords); // Convert coordinates to JTS polygon
                if(geom == null || geom.isEmpty()){
                    continue;
                }

                geom = GeometryUtils.cleanAndValidate(geom); // Clean and validate the geometry
                geometryToMeshes(geom, fillColor, meshList); // Convert geometry to meshes
            } else if (strokeColor != null) { // Process stroked shapes as lines
                if(coords == null || coords.length < 4){
                    continue;
                }

                LineString line = CoordinateGeometryFactory.lineStringFromCoords(coords); // Convert coordinates to JTS line
                if(line == null || line.isEmpty()){
                    continue;
                }

                // Set up buffer parameters for stroking
                BufferParameters bp = new BufferParameters();
                bp.setEndCapStyle(BufferParameters.CAP_SQUARE);
                bp.setJoinStyle(BufferParameters.JOIN_MITRE);
                bp.setMitreLimit(10.0);
                bp.setQuadrantSegments(1); // Minimize rounding

                // Buffer the line to create a polygonal representation
                BufferOp bufferOp = new BufferOp(line, bp);
                Geometry buffered = bufferOp.getResultGeometry(strokeWidth / 2.0);

                if(buffered.isEmpty()){
                    continue;
                }

                buffered = GeometryUtils.cleanAndValidate(buffered); // Clean and validate the buffered geometry
                geometryToMeshes(buffered, strokeColor, meshList); // Convert buffered geometry to meshes
            } else {
                // Log a warning if the shape has neither fill nor stroke
                System.out.println("[Warning] Shape has neither fill nor stroke.");
            }
        }
        return meshList; // Return the list of created meshes
    }

    
    /**
     * Recursively processes a Geometry object and converts it into a list of
     * ColoredMesh objects. The Geometry object is expected to be a Polygon or
     * a MultiPolygon. If it's a MultiPolygon, it iterates through each Polygon
     * and calls createAndAddMesh on it. If it's a Polygon, it calls
     * createAndAddMesh on it directly. If it's not a Polygon or a MultiPolygon,
     * it logs a message and does nothing.
     *
     * This method is called from the SVG shape loop, and it processes the final
     * geometry after all the transformations, such as buffering and cleaning.
     * The geometry is expected to be valid and non-empty, or it will be ignored.
     *
     * @param geom The Geometry object to process.
     * @param color The color to assign to the generated meshes.
     * @param outMeshes The list to add the generated meshes to.
     */
    private static void geometryToMeshes(Geometry geom, Color color, List<ColoredMesh> outMeshes) {
        // If it's a MultiPolygon, iterate each Polygon and recursively call
        // this method to process each Polygon.
        if (geom instanceof MultiPolygon) {
            MultiPolygon mp = (MultiPolygon) geom;
            for (int i = 0; i < mp.getNumGeometries(); i++) {
                Polygon p = (Polygon) mp.getGeometryN(i);
                // Recursively call this method to process each Polygon.
                geometryToMeshes(p, color, outMeshes);
            }
        } else if (geom instanceof Polygon) { // If it's a Polygon, call createAndAddMesh to process it directly.
            createAndAddMesh((Polygon) geom, color, outMeshes);
        } else { // If it's not a Polygon or a MultiPolygon, log a message and do nothing.
            // Could be lines or something else.
            System.out.println("[Info] geometryToMeshes: not a polygon or multipolygon => " + geom);
        }
    }

    
    /**
     * Given a Polygon and a Color, convert the Polygon into a list of
     * triangles and create a ColoredMesh from it. The Polygon is expected
     * to be a valid, non-empty Polygon or MultiPolygon. The method will
     * return early if the Polygon is empty or invalid. The method will
     * log a warning if the Polygon has no fill nor stroke color.
     * 
     * The method first extracts the exterior and interior rings from the
     * Polygon. Then it converts them into an Earcut-friendly format, which
     * is a list of coordinates and a list of hole indices. The exterior
     * ring is the main set of coordinates, and each interior ring is a hole.
     * Then it calls Earcut.earcut(...) with the list of coordinates and
     * hole indices, and gets a list of indices from it. The method then
     * converts the list of coordinates and indices into a Mesh, and creates
     * a ColoredMesh from it and adds it to the outMeshes list.
     * 
     * @param polygon The Polygon to process.
     * @param color The color to assign to the generated meshes.
     * @param outMeshes The list to add the generated meshes to.
     */
    private static void createAndAddMesh(Polygon polygon, Color c, List<ColoredMesh> outMeshes) {
        // If empty or invalid
        if (polygon.isEmpty()) return;

        // Convert polygon (with holes) to an Earcut-friendly format
        // 1) Exterior ring as the main set of coordinates
        // 2) Each interior ring is a hole. We track where each hole starts in the coords list.
        // Then call Earcut.earcut(...) with hole indices.

        // Exterior
        Coordinate[] exteriorCoords = polygon.getExteriorRing().getCoordinates();
        // JTS typically closes rings (last coord == first). Earcut doesn't want the duplicated final vertex.
        // We remove it so that Earcut doesn't get confused.
        exteriorCoords = removeClosingCoordinate(exteriorCoords);

        // Create a list to store the Earcut-friendly vertices
        List<Double> earcutVertices = new ArrayList<>();
        // Iterate through the exterior coordinates and add them to the list
        // as x and y coordinates
        for (Coordinate coord : exteriorCoords) {
            earcutVertices.add(coord.x);
            earcutVertices.add(coord.y);
        }
        
        // We'll record hole start indices here
        List<Integer> holes = new ArrayList<>();
        
        // Interiors
        int numHoles = polygon.getNumInteriorRing();
        int baseIndex = exteriorCoords.length; 
        for (int i = 0; i < numHoles; i++) {
            LineString holeLS = polygon.getInteriorRingN(i);
            Coordinate[] holeCoords = holeLS.getCoordinates();
            // JTS typically closes rings (last coord == first). Earcut doesn't want the duplicated final vertex.
            // We remove it so that Earcut doesn't get confused.
            holeCoords = removeClosingCoordinate(holeCoords);

            // The hole starts at the current size of earcutVertices / 2
            holes.add(baseIndex);
            // Iterate through the interior ring coordinates and add them to the list
            // as x and y coordinates
            for (Coordinate cHole : holeCoords) {
                earcutVertices.add(cHole.x);
                earcutVertices.add(cHole.y);
            }
            baseIndex += holeCoords.length;
        }

        // Convert the List<Double> to double[]
        double[] earcutVerticesArray = earcutVertices.stream().mapToDouble(Double::doubleValue).toArray();

        // Convert the List<Integer> to int[]
        int[] holesArray = holes.stream().mapToInt(Integer::intValue).toArray();

        // Earcut triangulation
        List<Integer> earcutIndices = Earcut.earcut(earcutVerticesArray, holesArray, 2);

        // Convert the List<Integer> to short[] or int[] for indices
        // If you have more than 32767 vertices, you need int indices.
        short[] indices = new short[earcutIndices.size()];
        for (int i = 0; i < earcutIndices.size(); i++) {
            indices[i] = earcutIndices.get(i).shortValue();
        }

        // Convert the List<Double> to float[] for vertices
        float[] vertices = new float[earcutVertices.size()];
        for (int i = 0; i < earcutVertices.size(); i++) {
            vertices[i] = earcutVertices.get(i).floatValue();
        }

        Mesh mesh = new Mesh(true, vertices.length / 2, indices.length, new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
        mesh.setVertices(vertices);
        mesh.setIndices(indices);

        float r = c.getRed()   / 255f;
        float g = c.getGreen() / 255f;
        float b = c.getBlue()  / 255f;
        float a = c.getAlpha() / 255f;

        outMeshes.add(new ColoredMesh(mesh, r, g, b, a, GL20.GL_TRIANGLES));
    }

    
    /**
     * JTS Polygon and friends often close rings by duplicating the first coordinate as the last.
     * This method removes that duplicate if it exists, returning a new Coordinate[] without it.
     * If the coordinate array is too short or doesn't have a duplicate, the input is returned unchanged.
     * @param coords The input coordinates to process
     * @return The processed coordinates, or the original if no duplicate was found
     */
    private static Coordinate[] removeClosingCoordinate(Coordinate[] coords) {
        if (coords.length > 1) {
            Coordinate first = coords[0];
            Coordinate last  = coords[coords.length - 1];
            if (first.equals2D(last)) {
                // Return a new array without the last coordinate
                Coordinate[] trimmed = new Coordinate[coords.length - 1];
                System.arraycopy(coords, 0, trimmed, 0, coords.length - 1);
                return trimmed;
            }
        }
        return coords;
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
    private static float[] shapeToPolygon(Shape shape) {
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
