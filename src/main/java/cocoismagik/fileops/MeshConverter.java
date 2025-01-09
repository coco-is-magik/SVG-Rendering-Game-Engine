package cocoismagik.fileops;

import cocoismagik.datastructures.ColoredMesh;
import cocoismagik.datastructures.EarcutTriangulationResult;
import cocoismagik.geometry.CoordinateArrayFactory;
import cocoismagik.geometry.CoordinateGeometryFactory;
import cocoismagik.geometry.GeometryUtils;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGElement;
import com.kitfox.svg.ShapeElement;
import java.awt.Color;
import java.awt.Shape;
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
    public static List<ColoredMesh> SVGDiagramToColoredMeshes(SVGDiagram diagram) throws Exception {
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
            //float[] coords = CoordinateArrayFactory.shapeToPolygonFloatArray(awtShape); // Convert shape to polygon coordinates
            List<float[]> coordsList = CoordinateArrayFactory.shapeToSubpathPolygons(awtShape); // Convert shape to subpath polygons

            for (float[] coords : coordsList) {
                if (fillColor != null) { // Process filled shapes
                    if (coords == null || coords.length < 6){
                        continue;
                    }
    
                    Geometry geom = CoordinateGeometryFactory.polygonFromCoords(coords); // Convert coordinates to JTS polygon
                    if(geom == null || geom.isEmpty()){
                        continue;
                    }
    
                    geom = GeometryUtils.cleanAndValidate(geom); // Clean and validate the geometry
                    meshList.addAll(geometryToColoredMeshList(geom, fillColor)); // Convert geometry to meshes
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
                    meshList.addAll(geometryToColoredMeshList(buffered, strokeColor)); // Convert buffered geometry to meshes
                } else {
                    // Log a warning if the shape has neither fill nor stroke
                    System.out.println("[Warning] Shape has neither fill nor stroke.");
                }
            }
            
        }
        return meshList; // Return the list of created meshes
    }

    /**
     * Takes a JTS Geometry object and a color, and converts it into a list of
     * ColoredMesh objects. The method processes the geometry as a whole, and
     * will handle MultiPolygons and Polygons. If the input geometry is neither
     * a Polygon nor a MultiPolygon, it is logged but otherwise ignored.
     * <br>
     * The method calls the polygonToColoredMesh method for each contained
     * Polygon, and adds the resulting ColoredMesh objects to the returned
     * list.
     * 
     * @param geom The Geometry object to convert.
     * @param color The color to assign to the generated mesh.
     * @return A list of ColoredMesh objects if the input is valid, otherwise an empty list.
     */
    private static List<ColoredMesh> geometryToColoredMeshList(Geometry geom, Color color) {
        
        List<ColoredMesh> outMeshes = new ArrayList<>();

        if (geom instanceof MultiPolygon) {
            MultiPolygon mp = (MultiPolygon) geom;
            for (int i = 0; i < mp.getNumGeometries(); i++) {
                try{
                    outMeshes.add(new ColoredMesh((Polygon) mp.getGeometryN(i), color, GL20.GL_TRIANGLES));
                } catch (IllegalArgumentException e){
                    System.out.println("[Error] geometryToMeshes handling multipolygon: " + e.getMessage());
                }
            }
        } else if (geom instanceof Polygon) { // If it's a Polygon, call createAndAddMesh to process it directly.
            try{
                outMeshes.add(new ColoredMesh((Polygon) geom, color, GL20.GL_TRIANGLES));
            } catch (IllegalArgumentException e){
                System.out.println("[Error] geometryToMeshes handling polygon: " + e.getMessage());
            }
        } else { // If it's not a Polygon or a MultiPolygon, log a message and do nothing.
            // Could be lines or something else.
            System.out.println("[Warning] geometryToMeshes: not a polygon or multipolygon => " + geom);
        }

        return outMeshes;
    }

    /**
     * Converts an EarcutTriangulationResult into a Mesh.
     * 
     * The EarcutTriangulationResult contains the triangulated vertices and indices.
     * This method converts the List<Integer> to short[] or int[] for the indices,
     * and the List<Double> to float[] for the vertices.
     * Then it creates a new Mesh object with the triangulated mesh.
     * The Mesh is configured with 2D vertices and indices.
     * 
     * @param tr The EarcutTriangulationResult to convert.
     * @return A Mesh object containing the triangulated mesh.
     */
    public static Mesh triangulationResultToMesh(EarcutTriangulationResult tr) {
        // Convert the List<Integer> to short[] or int[] for indices
        // If you have more than 32767 vertices, you need int indices.
        short[] indices = new short[tr.getEarcutIndices().size()];
        for (int i = 0; i < tr.getEarcutIndices().size(); i++) {
            indices[i] = tr.getEarcutIndices().get(i).shortValue();
        }

        // Convert the List<Double> to float[] for vertices
        float[] vertices = new float[tr.getEarcutVertices().size()];
        for (int i = 0; i < tr.getEarcutVertices().size(); i++) {
            vertices[i] = tr.getEarcutVertices().get(i).floatValue();
        }

        Mesh mesh = new Mesh(true, vertices.length / 2, indices.length, new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"));
        mesh.setVertices(vertices);
        mesh.setIndices(indices);
        return mesh;
    }
}
