package cocoismagik.rendering;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.utils.ShortArray;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.ShapeElement;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.math.EarClippingTriangulator;
import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

public class CustomSVGOperator {
    private static final float FLATNESS = 0.5f; // Controls curve flattening
    private EarClippingTriangulator triangulator = new EarClippingTriangulator();

    /**
     * Converts the given SVG diagram into a list of 2D meshes.
     * @param diagram the SVG diagram to convert
     * @return a list of 2D meshes, one for each shape in the diagram
     * @throws Exception should never be thrown
     */
    public List<Mesh> convertDiagramToMeshes(SVGDiagram diagram) throws Exception {
        List<Mesh> meshList = new ArrayList<>();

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
                    // Convert the Shape to a Mesh
                    Mesh m = convertShapeToMesh(awtShape, elem);
                    if (m != null) {
                        // Add the mesh to the list of meshes
                        meshList.add(m);
                    }
                }
            }
        }

        // Return the list of meshes
        return meshList;
    }

    
    /**
     * Recursively iterates through the SVG tree and collects all elements, including nested ones.
     * @param elem the element to start the search from
     * @return a list of all elements in the subtree rooted at <code>elem</code>
     */
    private List<SVGElement> getAllElements(SVGElement elem) {
        // The list of all elements in the subtree will be stored here
        List<SVGElement> list = new ArrayList<>();

        // Start by adding the root element itself to the list
        list.add(elem);

        // 'getChildren(null)' returns direct children of the element.
        // Check your version of Salamander for the correct method to get children.
        // Type safety is for fucking nerds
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
     * Converts the given Shape object into a 2D mesh.
     * @param shape the Shape object to convert
     * @param elem the SVG element that this shape belongs to
     * @return a 2D mesh, or null if no mesh can be created
     */
    private Mesh convertShapeToMesh(Shape shape, SVGElement elem) {
        // Flatten the shape
        // This means that the shape is decomposed into line segments
        // The FLATNESS parameter controls how much of a curve is flattened
        // into line segments
        float[] polygon = shapeToPolygon(shape);

        if (polygon == null || polygon.length < 6) {
            // Not enough vertices to form a polygon
            // A polygon needs at least 3 vertices
            return null;
        }

        // Triangulate the polygon
        // Triangulation takes a polygon (a list of 2D vertices)
        // and breaks it up into triangles (a list of 3 indices, each of which
        // indexes into the polygon's vertices)
        ShortArray indices = triangulator.computeTriangles(polygon);

        // Create a Mesh from polygon & indices
        // Assuming a simple vertex format: position only (x,y).
        // The first parameter is whether the mesh should be indexed or not
        // The second parameter is the number of vertices in the mesh
        // The third parameter is the number of indices in the mesh
        // The last parameter is the vertex format
        Mesh mesh = new Mesh(true,
                             polygon.length / 2,
                             indices.size,
                             new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));

        // Copy the polygon data into the mesh
        mesh.setVertices(polygon);

        // Copy the triangulation data into the mesh
        mesh.setIndices(indices.toArray());

        return mesh;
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
    private float[] shapeToPolygon(Shape shape) {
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
