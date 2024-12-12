package cocoismagik.rendering;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import java.awt.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.utils.ShortArray;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.SVGUniverse;
import com.kitfox.svg.ShapeElement;
import com.kitfox.svg.xml.StyleAttribute;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Matrix4;
import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.io.StringReader;
import java.net.URI;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

public class CustomSVGOperator {
    // A small data class to hold both the Mesh and its associated color
    private static class ColoredMesh {
        public Mesh mesh;
        public float r, g, b, a;
        public int renderMode; // e.g. GL20.GL_TRIANGLES or GL20.GL_LINES

        public ColoredMesh(Mesh mesh, float r, float g, float b, float a, int renderMode) {
            this.mesh = mesh;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
            this.renderMode = renderMode;
        }
    }

    private static final float FLATNESS = 0.5f; // Controls curve flattening
    private static EarClippingTriangulator triangulator = new EarClippingTriangulator();
    private static SVGDiagram diagram;
    private static List<List<ColoredMesh>> meshes = new ArrayList<>(); // Store the generated meshes
    private static Matrix4 projMatrix; // Declare projMatrix here
    private static ShaderProgram shader;

    private CustomSVGOperator() {}

    public static void loadSvgAsset(String svgPath) {
        // Attempt to load the SVG file
        try {
            // Get a file handle to the SVG file located in the assets directory
            //FileHandle svgFile = Gdx.files.internal("assets/basic_test.svg");
            FileHandle svgFile = Gdx.files.internal(svgPath);
            // Read the SVG file content into a string
            String svgContent = svgFile.readString();

            // Create an SVGUniverse to manage the SVG diagrams
            SVGUniverse universe = new SVGUniverse();
            // Load the SVG content into the universe and get a URI reference
            URI svgURI = universe.loadSVG(new StringReader(svgContent), "inlineSVG");
            // Retrieve the SVG diagram using the URI
            diagram = universe.getDiagram(svgURI);

            // Check if the diagram was successfully loaded
            if (diagram == null) {
                // Log an error message if the SVG diagram failed to load
                Gdx.app.error("MainMenuScreen", "Failed to load SVG diagram.");
            } else {
                // Convert the loaded SVG diagram into a list of meshes
                List<ColoredMesh> meshList = convertDiagramToMeshes(diagram);
                meshes.add(meshList);
            }
        } catch (Exception e) {
            // Log any exceptions that occur during the SVG loading process
            Gdx.app.error("MainMenuScreen", "Error loading SVG: " + e.getMessage(), e);
        }
    }

    public static void clearMeshes() {
        if (meshes != null) {
            for (List<ColoredMesh> m : meshes) {
                for (ColoredMesh cm : m) {
                    cm.mesh.dispose();
                }
                m.clear();
            }
            meshes.clear();
        }
    }

    public static void adjustProjectionMatrix() {
        // Define the width and height of the SVG coordinate space
        // These values determine how the SVG content is mapped to the screen
        // The SVG content will be drawn to fit within this width and height
        float svgWidth = 100f;  //FIXME: make this dynamic
        float svgHeight = 100f;

        // Create a new orthographic projection matrix
        // An orthographic projection matrix is used to map 2D coordinates to
        // normalized device coordinates (NDC) without perspective distortion.
        // The setToOrtho2D method sets up the matrix to map from 0,0 to svgWidth,svgHeight
        // This means that the top-left corner of the SVG will be at (0,0)
        // and the bottom-right corner will be at (svgWidth,svgHeight)
        projMatrix = new Matrix4().setToOrtho2D(0, 0, svgWidth, svgHeight);
    }

    public static void setupShader() {
        // Disable strict validation for shader programs
        ShaderProgram.pedantic = false;

        // Create a new shader program using specified vertex and fragment shader files
        shader = new ShaderProgram(
            Gdx.files.internal("shaders/path_vertex.glsl"), // Vertex shader path
            Gdx.files.internal("shaders/path_fragment.glsl") // Fragment shader path
        );

        // Check if the shader compilation was successful
        if (!shader.isCompiled()) {
            // Log an error message if the shader failed to compile
            Gdx.app.error("MainMenuScreen", "Shader compilation failed:\n" + shader.getLog());
        }
    }

    public static void renderTasks(float delta) {
        // Set the screen background color to black
        Gdx.gl.glClearColor(0, 0, 0, 1);

        // Clear the screen of any previous content
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Activate the custom shader program
        shader.bind();

        // Set the projection matrix uniform inside the shader program
        // This is necessary because the shader program needs to know how
        // to transform the vertices of the mesh into the correct position
        // on the screen.
        shader.setUniformMatrix("u_projTrans", projMatrix);

        if (meshes != null) {
            for (List<ColoredMesh> meshList : meshes) {
                // Loop through each mesh in the list of meshes
                // and render it using the custom shader program
                for (ColoredMesh cm : meshList) {
                    // If your shader just takes a_position, you might not need any uniforms
                    // This is because the shader program can get the position of the
                    // vertices directly from the mesh.
                    shader.setUniformf("u_color", cm.r, cm.g, cm.b, cm.a);
                    cm.mesh.render(shader, cm.renderMode);
                }
            }
        } else {
            // If the list of meshes is null, then there are no meshes to render
            // In this case, we should probably log an error message
            Gdx.app.error("MainMenuScreen", "Meshes is null");
        }
    }

    public static void deallocateShader() {
        // When the screen is finished being used, free up any allocated resources
        // This is important to prevent memory leaks and to ensure that the game
        // doesn't crash due to running out of memory
        if (shader != null) {
            // Dispose of the shader program
            // This will free up the allocated memory for the shader
            shader.dispose();
        }
    }

    private static ColoredMesh convertShapeToPolygonMesh(Shape shape, float r, float g, float b, float a) {
        float[] polygon = shapeToPolygon(shape);
        if (polygon == null || polygon.length < 6) return null;
    
        ShortArray indices = triangulator.computeTriangles(polygon);
        Mesh mesh = new Mesh(true,
                             polygon.length / 2,
                             indices.size,
                             new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
        mesh.setVertices(polygon);
        mesh.setIndices(indices.toArray());
    
        return new ColoredMesh(mesh, r, g, b, a, GL20.GL_TRIANGLES);
    }

    private static ColoredMesh convertShapeToLineMesh(Shape shape, float r, float g, float b, float a) {
        float[] lineVertices = shapeToPolygon(shape);
        // For lines, a shape might just be a path with M/L commands, no closing:
        if (lineVertices == null || lineVertices.length < 4) {
            // Need at least 2 points (4 floats) to form a single line
            return null;
        }
    
        // Create a mesh for lines
        // No indices needed if we are just drawing them as a line strip or line segments
        Mesh mesh = new Mesh(true,
                             lineVertices.length / 2,
                             0,
                             new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
        mesh.setVertices(lineVertices);
    
        return new ColoredMesh(mesh, r, g, b, a, GL20.GL_LINES);
    }

    /**
     * Converts the given SVG diagram into a list of 2D meshes.
     * @param diagram the SVG diagram to convert
     * @return a list of 2D meshes, one for each shape in the diagram
     * @throws Exception should never be thrown
     */
    private static List<ColoredMesh> convertDiagramToMeshes(SVGDiagram diagram) throws Exception {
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
                        System.out.println("[Error] Could not find color, ignorning element..");
                    }
                }
            }
        }

        // Return the list of meshes
        return meshList;
    }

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

    
    /**
     * Recursively iterates through the SVG tree and collects all elements, including nested ones.
     * @param elem the element to start the search from
     * @return a list of all elements in the subtree rooted at <code>elem</code>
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
     * Decomposes a {@link Shape} into a list of line segments
     * (a polygon) so that it can be used to create a Mesh.
     * <p>
     * This method takes a Shape and breaks it up into the
     * individual line segments that make it up.
     * <p>
     * The method first gets a {@link PathIterator} from the Shape
     * and then iterates over each segment of the path.
     * <p>
     * For each segment, it adds the end point of that segment to
     * the list of vertices.
     * <p>
     * If the segment is a {@link PathIterator#SEG_CLOSE} then
     * it adds an extra vertex to close the polygon.
     * <p>
     * The method returns an array of floats representing the
     * vertices of the polygon.
     * <p>
     * If the Shape is empty (i.e., it has no vertices), then
     * the method returns null.
     * @param shape the Shape to decompose into a polygon
     * @return an array of floats representing the vertices of the polygon
     *         or null if the Shape is empty
     */
    private static float[] shapeToPolygon(Shape shape) {
        // Decompose the Shape into line segments using PathIterator
        // The FLATNESS parameter requests that Bezier curves are flattened automatically
        PathIterator pi = shape.getPathIterator(new AffineTransform(), FLATNESS);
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
}
