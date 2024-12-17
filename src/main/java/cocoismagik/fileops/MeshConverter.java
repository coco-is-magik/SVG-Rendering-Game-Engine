package cocoismagik.fileops;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.ShapeElement;
import com.kitfox.svg.xml.StyleAttribute;
import cocoismagik.datastructures.ColoredMesh;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.awt.Shape;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.operation.buffer.BufferParameters;

public class MeshConverter {
    private MeshConverter(){}

    private static final GeometryFactory GEOM_FACTORY = new GeometryFactory();
    private static final EarClippingTriangulator TRIANGULATOR = new EarClippingTriangulator();

    /**
     * Converts an SVG diagram to a list of 2D meshes, each associated with a color.
     * 
     * The conversion process works as follows:
     * <ol>
     * <li>Get the root element of the diagram</li>
     * <li>Get all elements, including nested ones</li>
     * <li>Iterate through elements and look for shape elements</li>
     * <li>If a shape element is found, get its Shape object</li>
     * <li>If the shape object is valid, get its fill and stroke colors</li>
     * <li>If the fill color is valid, treat the shape as a polygon and convert it to a mesh</li>
     * <li>If the fill color is not valid but the stroke color is, treat the shape as a line and convert it to a mesh</li>
     * <li>If neither fill nor stroke colors are valid, log an error message and ignore the element</li>
     * </ol>
     * 
     * @param diagram The SVG diagram to convert
     * @return A list of 2D meshes, each associated with a color
     * @throws Exception If an error occurs during the conversion process
     */
    public static List<ColoredMesh> convertDiagramToMeshes(SVGDiagram diagram) throws Exception {
        List<ColoredMesh> meshList = new ArrayList<>();

        SVGElement root = diagram.getRoot();
        if (root == null) {
            return meshList;
        }

        List<SVGElement> allElements = getAllElements(root);

        for (SVGElement elem : allElements) {
            if (elem instanceof ShapeElement) {
                ShapeElement shapeElem = (ShapeElement) elem;
                Shape awtShape = shapeElem.getShape();
                if (awtShape != null) {
                    Color fillColor = getColor(shapeElem, "fill");
                    Color strokeColor = getColor(shapeElem, "stroke");

                    // Optional: read stroke-width
                    float strokeWidth = getStrokeWidth(shapeElem);

                    if (fillColor != null) {
                        // Filled polygon
                        float[] coords = shapeToPolygon(awtShape);
                        if (coords == null || coords.length < 6) continue; // Need at least 3 points
                        
                        Polygon polygon = shapeToJTSPolygon(coords);
                        if (polygon != null && !polygon.isEmpty()) {
                            ColoredMesh cm = polygonToMesh(polygon, fillColor, GL20.GL_TRIANGLES);
                            if (cm != null) meshList.add(cm);
                        }
                    } else if (strokeColor != null) {
                        // Stroked line: Convert the shape to a line, then buffer it to create a polygon
                        float[] coords = shapeToPolygon(awtShape);
                        if (coords == null || coords.length < 4) continue; // Need at least 2 points for a line
                        
                        LineString line = shapeToJTSLineString(coords);
                        if (line != null && !line.isEmpty()) {
                            // Buffer the line to create a stroked polygon
                            // Adjust parameters as needed: quadrantSegments for smoothness, etc.
                            int quadrantSegments = 1; // Minimizes rounding
                            Geometry buffered = line.buffer(strokeWidth / 2.0, quadrantSegments, BufferParameters.CAP_SQUARE);
                            if(buffered instanceof MultiPolygon){
                                System.out.println("Buffered to multipolygon");
                            } else if (buffered instanceof Polygon) {
                                System.out.println("Buffered to polygon");
                            }
                            Polygon strokePoly = (Polygon) buffered;
                            System.out.println("Interior Rings: " + strokePoly.getNumInteriorRing());
                            System.out.println("Is Valid: " + strokePoly.isValid());
                            strokePoly = (Polygon) strokePoly.buffer(0);
                            if (strokePoly != null && !strokePoly.isEmpty()) {
                                ColoredMesh cm = polygonToMesh(strokePoly, strokeColor, GL20.GL_TRIANGLES);
                                if (cm != null) meshList.add(cm);
                            }
                        }
                    } else {
                        System.out.println("[Error] Could not find fill or stroke color for element...");
                    }
                }
            }
        }

        return meshList;
    }

    private static ColoredMesh polygonToMesh(Polygon polygon, Color c, int renderMode) {
        // Extract exterior ring
        Coordinate[] coords = polygon.getExteriorRing().getCoordinates();
        float[] vertices = new float[coords.length * 2];
        for (int i = 0; i < coords.length; i++) {
            vertices[i*2] = (float) coords[i].x;
            vertices[i*2+1] = (float) coords[i].y;
        }

        // Triangulate
        ShortArray indices = TRIANGULATOR.computeTriangles(vertices);
        if (indices.size < 3) return null; // Not enough to form a triangle

        // Create mesh
        VertexAttribute va = new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position");
        Mesh mesh = new Mesh(true, vertices.length/2, indices.size, va);
        mesh.setVertices(vertices);
        mesh.setIndices(indices.toArray());

        float r = c.getRed()/255f;
        float g = c.getGreen()/255f;
        float b = c.getBlue()/255f;
        float a = c.getAlpha()/255f;

        return new ColoredMesh(mesh, r, g, b, a, renderMode);
    }

    private static Polygon shapeToJTSPolygon(float[] coords) {
        if (coords.length < 6) return null; // Need at least 3 points
        // Ensure polygon is closed
        if (coords[0] != coords[coords.length-2] || coords[1] != coords[coords.length-1]) {
            // If not closed, close it
            float[] closed = new float[coords.length+2];
            System.arraycopy(coords, 0, closed, 0, coords.length);
            closed[closed.length-2] = coords[0];
            closed[closed.length-1] = coords[1];
            coords = closed;
        }

        Coordinate[] cArray = new Coordinate[coords.length/2];
        for (int i = 0; i < coords.length; i+=2) {
            cArray[i/2] = new Coordinate(coords[i], coords[i+1]);
        }
        LinearRing shell = GEOM_FACTORY.createLinearRing(cArray);
        return GEOM_FACTORY.createPolygon(shell);
    }

    private static LineString shapeToJTSLineString(float[] coords) {
        if (coords.length < 4) return null; // Need at least 2 points
        Coordinate[] cArray = new Coordinate[coords.length/2];
        for (int i = 0; i < coords.length; i+=2) {
            cArray[i/2] = new Coordinate(coords[i], coords[i+1]);
        }
        return GEOM_FACTORY.createLineString(cArray);
    }

    private static float getStrokeWidth(ShapeElement shapeElem) throws SVGException {
        StyleAttribute strokeWidthAttr = new StyleAttribute("stroke-width");
        if (shapeElem.getStyle(strokeWidthAttr)) {
            String val = strokeWidthAttr.getStringValue();
            try {
                return Float.parseFloat(val);
            } catch (NumberFormatException e) {
                // ignore and fall through to default
            }
        }
        return 1.0f; // default stroke width
    }

    /**
     * Decomposes a given shape into a series of vertices representing a polygon.
     * The shape is flattened using PathIterator, and the resulting vertices are
     * stored in a FloatArray.
     * <p>
     * If the shape has less than 3 points, the method returns null.
     * <p>
     * The resulting array has the format x1, y1, x2, y2, ..., xn, yn.
     * 
     * @param shape The shape to convert
     * @return A float array representing the vertices of the polygon, or null if the shape is empty
     */
    private static float[] shapeToPolygon(Shape shape) {
        // Decompose the Shape into line segments using PathIterator
        PathIterator pi = shape.getPathIterator(new AffineTransform());
        FloatArray vertices = new FloatArray();

        // start and last point of the path
        float[] coords = new float[6];
        float startX = 0, startY = 0;
        float lastX = 0, lastY = 0;

        // Iterate over each segment of the path
        while (!pi.isDone()) {
            // Get the type of the current segment
            int segType = pi.currentSegment(coords);

            switch (segType) {
                // A move to segment
                // This just sets the last (and start) point of the path
                case PathIterator.SEG_MOVETO:
                    startX = coords[0];
                    startY = coords[1];
                    lastX = startX;
                    lastY = startY;
                    vertices.add(lastX);
                    vertices.add(lastY);
                    break;

                // A line to segment
                // This adds the end point of the segment to the list of vertices
                case PathIterator.SEG_LINETO:
                    lastX = coords[0];
                    lastY = coords[1];
                    vertices.add(lastX);
                    vertices.add(lastY);
                    break;

                // A close segment
                // This adds an extra vertex to close the polygon
                case PathIterator.SEG_CLOSE:
                    // Only add the extra vertex if it's not already there
                    if (lastX != startX || lastY != startY) {
                        vertices.add(startX);
                        vertices.add(startY);
                    }
                    break;

                // If there were SEG_CUBICTO or SEG_QUADTO, they should be flattened automatically.
                // Otherwise, handle them similarly by adding line segments.
                default:
                    break;
            }

            // Move to the next segment
            pi.next();
        }

        // If the Shape is empty, return null
        return vertices.size > 0 ? vertices.toArray() : null;
    }

    /**
     * Gets all elements in the subtree rooted at the given element.
     * 
     * The subtree is traversed recursively, and all elements are added to the list.
     * 
     * @param elem The root element of the subtree
     * @return A list of all elements in the subtree
     */
    private static List<SVGElement> getAllElements(SVGElement elem) {
        // The list of all elements in the subtree will be stored here
        List<SVGElement> list = new ArrayList<>();

        // Start by adding the root element itself to the list
        list.add(elem);

        // 'getChildren(null)' returns direct children of the element.
        // Check your version of Salamander for the correct method to get children.
        // Type safety is for fucking nerds
        @SuppressWarnings("unchecked")
        List<SVGElement> children = elem.getChildren(null);

        // If the element has children, recursively search the subtree
        if (children != null) {
            // Iterate through the children
            for (SVGElement child : children) {
                // For each child, add all elements in the subtree rooted at that child to the list
                list.addAll(getAllElements(child));
            }
        }

        // Return the complete list of elements
        return list;
    }

    /**
     * Gets the color of the given shape element for the given attribute name.
     * 
     * The attribute name is either "fill" or "stroke".
     * 
     * If the shape element does not have the attribute defined, a default color of null is returned.
     * 
     * The color is parsed as follows:
     * - a hex string like "#RRGGBB" or "#RGB"
     * - a named SVG color like "blue", "red", "green"
     * - an rgb() functional notation like "rgb(0,0,255)"
     * 
     * @param shapeElem The shape element to get the color from
     * @param attrName The attribute name to get (either "fill" or "stroke")
     * @return The parsed color, or null if the attribute is not defined or invalid
     * @throws SVGException If there is an issue with the SVG shape element
     */
    private static Color getColor(ShapeElement shapeElem, String attrName) throws SVGException {
        // Create a StyleAttribute object for the "fill" property
        StyleAttribute colorAttr = new StyleAttribute(attrName);

        // Attempt to retrieve the attribute from the shape's style
        boolean hasColor = shapeElem.getStyle(colorAttr);
        if (!hasColor) {
            // The shape doesn't have the attribute defined, return a default color or null
            return null;
        }

        // Get the attribute's value as a string
        String colorValue = colorAttr.getStringValue();
        if (colorValue == null || colorValue.isEmpty() || "none".equalsIgnoreCase(colorValue)) {
            // No valid color specified
            return null;
        }

        // Now parse the colorValue. It can be:
        // - a hex string like "#RRGGBB" or "#RGB"
        // - a named SVG color like "blue", "red", "green"
        // - an rgb() functional notation like "rgb(0,0,255)"

        // Try parsing as a hex or named color first
        return parseSVGColor(colorValue);
    }

    /**
     * Parses an SVG color string and converts it into a Color object.
     * 
     * The color string can be in various formats:
     * - A hex string starting with '#' (e.g., "#RRGGBB" or "#RGB")
     * - An rgb() functional notation (e.g., "rgb(0,0,255)")
     * - A named SVG color (e.g., "blue", "red", "green", etc.)
     * 
     * If the color is in hex format, it delegates parsing to parseHexColor().
     * If the color is in rgb() format, it delegates parsing to parseRgbColor().
     * If the color is a named color, it maps the name to a predefined Color.
     * 
     * @param value The SVG color string to parse
     * @return The corresponding Color object
     *         Defaults to Color.BLACK if the color is unknown or invalid
     */
    private static Color parseSVGColor(String value) {
        value = value.trim().toLowerCase();

        // If it starts with '#', treat it as a hex code
        if (value.startsWith("#")) {
            return parseHexColor(value);
        }

        // If it's an rgb(...) notation
        if (value.startsWith("rgb(") && value.endsWith(")")) {
            return parseRgbColor(value);
        }

        // Otherwise, assume it's a named color. You can map named SVG colors to their hex.
        // For brevity, let's just handle a few common named colors:
        switch (value) {
            case "blue": return Color.BLUE;
            case "red": return Color.RED;
            case "green": return Color.GREEN;
            case "black": return Color.BLACK;
            case "white": return Color.WHITE;
            // Add more named colors as needed, or maintain a dictionary of CSS color names.
            default:
                // If unknown, default to black or throw an exception.
                return Color.BLACK;
        }
    }

    /**
     * Parses a hex color string and converts it into a Color object.
     * 
     * The hex string can be in either shorthand (#RGB) or full (#RRGGBB) format.
     * 
     * @param hex The hex color string to parse
     * @return The corresponding Color object
     */
    private static Color parseHexColor(String hex) {
        // Remove the '#' from the start
        hex = hex.substring(1);
        // Expand shorthand (#RGB) to full (#RRGGBB) if needed
        if (hex.length() == 3) {
            char r = hex.charAt(0);
            char g = hex.charAt(1);
            char b = hex.charAt(2);
            hex = "" + r + r + g + g + b + b;
        }
        int rgb = Integer.parseInt(hex, 16);
        return new Color(rgb);
    }

    /**
     * Parses an RGB color string and converts it into a Color object.
     * 
     * The string must be in the format "rgb(r,g,b)" where r, g, and b are
     * integers from 0 to 255.
     * 
     * @param rgbStr The RGB color string to parse
     * @return The corresponding Color object
     */
    private static Color parseRgbColor(String rgbStr) {
        // Format: rgb(r,g,b)
        // Extract the part inside parentheses
        String inner = rgbStr.substring(rgbStr.indexOf('(') + 1, rgbStr.lastIndexOf(')'));
        String[] parts = inner.split(",");
        if (parts.length < 3) return Color.BLACK;

        int r = Integer.parseInt(parts[0].trim());
        int g = Integer.parseInt(parts[1].trim());
        int b = Integer.parseInt(parts[2].trim());
        return new Color(r, g, b);
    }
}
