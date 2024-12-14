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

public class MeshConverter {
    private MeshConverter(){}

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

        // Get the root element of the diagram
        SVGElement root = diagram.getRoot();
        if (root == null) {
            // If there is no root element, there are no other elements
            return meshList;
        }

        // Get all elements, including nested ones
        List<SVGElement> allElements = getAllElements(root);

        // Iterate through elements and look for shape elements
        // Shape elements are the only ones that can be converted to 2D meshes
        for (SVGElement elem : allElements) {
            if (elem instanceof ShapeElement) {
                // SVGShapeElement provides a Shape object
                ShapeElement shapeElem = (ShapeElement) elem;
                Shape awtShape = shapeElem.getShape();
                if (awtShape != null) {
                    Color fillColor = getColor(shapeElem, "fill");
                    Color strokeColor = getColor(shapeElem, "stroke");

                    Color finalColor;
                    float r,g,b,a;

                    // Decide final color and rendering mode
                    if (fillColor != null) {
                        // We have a fill, treat as polygon
                        finalColor = fillColor;
                        r = finalColor.getRed() / 255f;
                        g = finalColor.getGreen() / 255f;
                        b = finalColor.getBlue() / 255f;
                        a = finalColor.getAlpha() / 255f;

                        ColoredMesh cm = convertShapeToPolygonMesh(awtShape, r, g, b, a);
                        if (cm != null) meshList.add(cm);
                    } else if (strokeColor != null) {
                        // No fill, but stroke is present, treat as lines
                        finalColor = strokeColor;
                        r = finalColor.getRed() / 255f;
                        g = finalColor.getGreen() / 255f;
                        b = finalColor.getBlue() / 255f;
                        a = finalColor.getAlpha() / 255f;

                        ColoredMesh cm = convertShapeToLineMesh(awtShape, r, g, b, a);
                        if (cm != null) meshList.add(cm);
                    } else {
                        // Neither fill nor stroke, fallback or ignore
                        System.out.println("[Error] Could not find color for element...");
                    }
                }
            }
        }

        // Return the list of meshes
        return meshList;
    }

    /**
     * Converts a given shape to a mesh representing a polygon. The polygon is triangulated
     * using the Ear Clipping algorithm, and the resulting mesh is then returned as a ColoredMesh.
     * <p>
     * If the shape cannot be converted to a polygon (i.e., it is empty, or a point, or a line),
     * the method returns null.
     * <p>
     * The returned ColoredMesh has the given color and is set to render in GL_TRIANGLES mode.
     * 
     * @param shape The shape to convert
     * @param r The red component of the color
     * @param g The green component of the color
     * @param b The blue component of the color
     * @param a The alpha component of the color
     * @return A ColoredMesh representing the polygon, or null if the shape cannot be converted
     */
    private static ColoredMesh convertShapeToPolygonMesh(Shape shape, float r, float g, float b, float a) {
        // Convert the shape into a series of float coordinates representing the polygon's vertices
        float[] polygon = shapeToPolygon(shape);

        // Check if the conversion was successful and the polygon has at least 3 points (6 floats)
        if (polygon == null || polygon.length < 6) return null;
        
        // Create an EarClippingTriangulator to handle polygon triangulation
        EarClippingTriangulator triangulator = new EarClippingTriangulator();

        // Compute the indices for the triangles using the Ear Clipping algorithm
        ShortArray indices = triangulator.computeTriangles(polygon);

        // Create a new Mesh object to hold the polygon vertices and indices
        VertexAttribute va = new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position");
        int verts = polygon.length / 2; // Number of vertices
        int i = indices.size; // Number of indices
        Mesh mesh = new Mesh(true, verts, i, va);

        // Set the vertices into the mesh
        mesh.setVertices(polygon);

        // Set the indices into the mesh
        mesh.setIndices(indices.toArray());

        // Return a new ColoredMesh object representing the polygon, with the specified color and render mode
        return new ColoredMesh(mesh, r, g, b, a, GL20.GL_TRIANGLES);
    }

    /**
     * Converts a given shape to a mesh representing a series of lines. 
     * The shape is translated into line vertices and used to create a mesh 
     * with GL_LINES render mode.
     * <p>
     * If the shape cannot be converted to a line (i.e., it has less than 2 points),
     * the method returns null.
     * <p>
     * The returned ColoredMesh has the given color and is set to render in GL_LINES mode.
     * 
     * @param shape The shape to convert
     * @param r The red component of the color
     * @param g The green component of the color
     * @param b The blue component of the color
     * @param a The alpha component of the color
     * @return A ColoredMesh representing the lines, or null if the shape cannot be converted
     */
    private static ColoredMesh convertShapeToLineMesh(Shape shape, float r, float g, float b, float a) {
        float[] lineVertices = shapeToPolygon(shape);
        // For lines, a shape might just be a path with M/L commands, no closing:
        if (lineVertices == null || lineVertices.length < 4) {
            // Need at least 2 points (4 floats) to form a single line
            return null;
        }
    
        // Create a mesh for lines
        // No indices needed if we are just drawing them as a line strip or line segments
        VertexAttribute va = new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position");
        int verts = lineVertices.length / 2; // Number of vertices
        Mesh mesh = new Mesh(true, verts, 0, va);
        mesh.setVertices(lineVertices);
    
        return new ColoredMesh(mesh, r, g, b, a, GL20.GL_LINES);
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
