package cocoismagik.fileops;

import cocoismagik.datastructures.ColoredMesh;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.ShapeElement;
import com.kitfox.svg.xml.StyleAttribute;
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
import org.locationtech.jts.simplify.TopologyPreservingSimplifier;

public class MeshConverter {

    private MeshConverter(){}

    private static final GeometryFactory GEOM_FACTORY = new GeometryFactory();

    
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

        List<SVGElement> allElements = getAllElements(root); // Retrieve all SVG elements recursively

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
            Color fillColor = getColor(shapeElem, "fill");
            Color strokeColor = getColor(shapeElem, "stroke");
            float strokeWidth = getStrokeWidth(shapeElem);
            float[] coords = shapeToPolygon(awtShape); // Convert shape to polygon coordinates

            if (fillColor != null) { // Process filled shapes
                if (coords == null || coords.length < 6){
                    continue;
                }

                Geometry geom = polygonFromCoords(coords); // Convert coordinates to JTS polygon
                if(geom == null || geom.isEmpty()){
                    continue;
                }

                geom = cleanAndValidate(geom); // Clean and validate the geometry
                geometryToMeshes(geom, fillColor, meshList); // Convert geometry to meshes
            } else if (strokeColor != null) { // Process stroked shapes as lines
                if(coords == null || coords.length < 4){
                    continue;
                }

                LineString line = lineStringFromCoords(coords); // Convert coordinates to JTS line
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

                buffered = cleanAndValidate(buffered); // Clean and validate the buffered geometry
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
    private static Geometry polygonFromCoords(float[] coords) {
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
    private static LineString lineStringFromCoords(float[] coords) {
        if (coords.length < 4) return null;
        Coordinate[] cArray = new Coordinate[coords.length / 2];
        for (int i = 0; i < coords.length; i += 2) {
            // Create a Coordinate object from each pair of floats in the input array
            cArray[i/2] = new Coordinate(coords[i], coords[i+1]);
        }
        // Create a LineString from the Coordinate array
        return GEOM_FACTORY.createLineString(cArray);
    }

    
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
    private static Geometry cleanAndValidate(Geometry geom) {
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

    
    /**
     * Retrieves the stroke width from a given ShapeElement.
     * <p>
     * This method attempts to extract the "stroke-width" attribute from the 
     * specified ShapeElement's style. If the attribute is present and valid, 
     * it parses and returns the stroke width as a float. If the attribute is 
     * not present or cannot be parsed, it returns a default stroke width of 1.0f.
     * <p>
     * This method assumes that the stroke width is specified in SVG-compatible 
     * units (e.g., pixels).
     *
     * @param shapeElem The ShapeElement from which to retrieve the stroke width.
     * @return The stroke width as a float, or 1.0f if not specified or invalid.
     * @throws SVGException If there is an issue accessing the style attribute.
     */
    private static float getStrokeWidth(ShapeElement shapeElem) throws SVGException {
        // Create a new StyleAttribute for the "stroke-width" property
        StyleAttribute strokeWidthAttr = new StyleAttribute("stroke-width");
        
        // Attempt to retrieve the "stroke-width" attribute from the shape's style
        if (shapeElem.getStyle(strokeWidthAttr)) {
            // If successful, get the attribute value as a string
            String val = strokeWidthAttr.getStringValue();
            try {
                // Attempt to parse the string value as a float
                return Float.parseFloat(val);
            } catch (NumberFormatException e) {
                // If parsing fails, catch the exception and fall through to return the default value
            }
        }
        
        // Return a default stroke width if the attribute is not present or cannot be parsed
        return 1.0f;
    }

    /**
     * Retrieves a list of all SVG elements in the specified element's subtree.
     * This method recursively traverses the element tree and adds all elements
     * to a list, which is returned.
     * <p>
     * The method starts by adding the specified element to the list.
     * Then it gets the children of the element (if any) and recursively calls
     * itself on each of the children. All the elements found in the children's
     * subtrees are added to the list.
     * <p>
     * The method returns the list of all elements found in the subtree.
     *
     * @param elem The starting element for the traversal.
     * @return A list of all elements in the subtree of {@code elem}.
     */
    private static List<SVGElement> getAllElements(SVGElement elem) {
        // The list to store all the elements
        List<SVGElement> list = new ArrayList<>();

        // Start by adding the specified element to the list
        list.add(elem);

        // Get the children of the element (if any)
        @SuppressWarnings("unchecked")
        List<SVGElement> children = elem.getChildren(null);
        if (children != null) {
            // Recursively call this method on each of the children
            for (SVGElement child : children) {
                // Add all the elements found in the child's subtree to the list
                list.addAll(getAllElements(child));
            }
        }
        // Return the list of all elements found in the subtree
        return list;
    }

    
    /**
     * Retrieves the color associated with the specified attribute name for the
     * given ShapeElement. The method returns null if the attribute is not
     * present or if the attribute value is "none".
     *
     * @param shapeElem The ShapeElement from which to retrieve the color.
     * @param attrName The name of the attribute for which to retrieve the color
     *                  (e.g., "fill" or "stroke").
     * @return The color associated with the attribute, or null if the attribute
     *         is not present or if the attribute value is "none".
     * @throws SVGException If there is an issue accessing the style attribute.
     */
    private static Color getColor(ShapeElement shapeElem, String attrName) throws SVGException {
        // Create a new StyleAttribute for the specified attribute name
        StyleAttribute colorAttr = new StyleAttribute(attrName);

        // Attempt to retrieve the attribute from the shape's style
        if (!shapeElem.getStyle(colorAttr)) {
            // If the attribute is not present, return null
            return null;
        }

        // Get the attribute value as a string
        String colorValue = colorAttr.getStringValue();

        // If the attribute value is null, empty, or "none", return null
        if (colorValue == null || colorValue.isEmpty() || "none".equalsIgnoreCase(colorValue)) {
            return null;
        }

        // Parse the string color value as a Color
        return parseSVGColor(colorValue);
    }

    /**
     * Parses a color value given as a string, and returns a Color object for
     * the parsed color. The method supports the following color formats:
     * <ul>
     *   <li>Hexadecimal color values: These are specified as a string of the
     *       form "#rrggbb", where "rr", "gg", and "bb" are the red, green, and
     *       blue components of the color, respectively, specified as two-digit
     *       hexadecimal numbers. For example, "#ff0000" represents the color
     *       red.
     *   </li>
     *   <li>RGB color values: These are specified as a string of the form
     *       "rgb(rrr,ggg,bbb)", where "rrr", "ggg", and "bbb" are the red,
     *       green, and blue components of the color, respectively, specified
     *       as three-digit decimal numbers. For example, "rgb(255,0,0)"
     *       represents the color red.
     *   </li>
     *   <li>Named color values: The method supports the following named color
     *       values: "blue", "green", "red", "black", and "white". For example,
     *       "red" represents the color red.
     *   </li>
     * </ul>
     * If the specified color value is not recognized, the method returns
     * Color.BLACK.
     *
     * @param value The color value to parse, specified as a string.
     * @return A Color object for the parsed color.
     */
    private static Color parseSVGColor(String value) {
        // Trim leading and trailing whitespace from the color value
        value = value.trim().toLowerCase();
        
        // Check if the color value is a hexadecimal color value
        if (value.startsWith("#")) {
            // If so, parse the color value as a hexadecimal color value
            return parseHexColor(value);
        }
        
        // Check if the color value is an RGB color value
        if (value.startsWith("rgb(") && value.endsWith(")")) {
            // If so, parse the color value as an RGB color value
            return parseRgbColor(value);
        }
        
        // Check if the color value is a named color value
        switch (value) {
            // If so, return the corresponding Color object
            case "blue":
                return Color.BLUE;
            case "red":
                return Color.RED;
            case "green":
                return Color.GREEN;
            case "black":
                return Color.BLACK;
            case "white":
                return Color.WHITE;
            default:
                // If the color value is not recognized, return Color.BLACK
                return Color.BLACK;
        }
    }

    /**
     * Parses a hexadecimal color value and returns a Color object for the parsed color.
     * <p>
     * This method handles both three-digit and six-digit hexadecimal color values.
     * If the input is a three-digit color value, it expands it to a six-digit value by
     * repeating each digit. For example, "#123" becomes "#112233".
     * <p>
     * Once the color value is expanded to six digits, it is parsed into an integer,
     * representing the RGB components. This integer is then used to create a Color object.
     * <p>
     * If the input is not a valid hexadecimal color string, the method will throw an exception.
     *
     * @param hex The hexadecimal color value to parse, specified as a string, starting with '#'.
     * @return A Color object representing the parsed color.
     */
    private static Color parseHexColor(String hex) {
        // Remove the leading '#' character from the hex string
        hex = hex.substring(1); 
        
        // Check if the hex string is a shorthand three-digit format
        if (hex.length() == 3) {
            // Extract the individual red, green, and blue components as characters
            char r = hex.charAt(0);
            char g = hex.charAt(1);
            char b = hex.charAt(2);
            
            // Expand each component to a two-digit format by repeating the character
            hex = "" + r + r + g + g + b + b;
        }
        
        // Parse the expanded six-digit hex string to an integer, which represents the RGB value
        int rgb = Integer.parseInt(hex, 16);
        
        // Create and return a new Color object using the parsed integer value
        return new Color(rgb);
    }

    /**
     * Parses an RGB color value string and returns a Color object for the parsed color.
     * <p>
     * The RGB color value is expected to be in the format "rgb(rrr,ggg,bbb)",
     * where "rrr", "ggg", and "bbb" are the red, green, and blue components,
     * respectively, specified as decimal numbers. If the input is not in the
     * expected format or contains fewer than three components, the method
     * returns Color.BLACK.
     * <p>
     * This method assumes that the input string is well-formed and does not
     * perform extensive validation beyond checking the number of components.
     * <p>
     * This method will extract the RGB components from the input string as
     * follows:
     * <ol>
     * <li>First, it will extract the inner string enclosed by parentheses from
     * the input string. For example, if the input string is "rgb(1,2,3)",
     * the inner string will be "1,2,3".</li>
     * <li>Next, it will split the inner string by the comma character and
     * store the split strings in an array. For example, if the inner string
     * is "1,2,3", the array will contain the strings "1", "2", and "3".</li>
     * <li>Finally, it will attempt to parse the first three strings in the
     * array as integers and create a Color object using the parsed integer
     * values. If the array contains fewer than three elements, the method
     * will return Color.BLACK.
     * </ol>
     *
     * @param rgbStr The RGB color value to parse, specified as a string.
     * @return A Color object representing the parsed color, or Color.BLACK if the input is invalid.
     */
    private static Color parseRgbColor(String rgbStr) {
        // Extract the inner string enclosed by parentheses from the input string
        String inner = rgbStr.substring(rgbStr.indexOf('(') + 1, rgbStr.lastIndexOf(')'));

        // Split the inner string by the comma character and store the split strings in an array
        String[] parts = inner.split(",");

        // Check if the array contains at least three elements
        if (parts.length < 3) return Color.BLACK;

        // Attempt to parse the first three strings in the array as integers
        int r = Integer.parseInt(parts[0].trim());
        int g = Integer.parseInt(parts[1].trim());
        int b = Integer.parseInt(parts[2].trim());

        // Create and return a new Color object using the parsed integer values
        return new Color(r, g, b);
    }
}
