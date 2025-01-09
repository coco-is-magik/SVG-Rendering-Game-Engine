package cocoismagik.geometry;

import java.util.ArrayList;
import java.util.List;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.awt.geom.GeneralPath;

public class CoordinateArrayFactory {

    private CoordinateArrayFactory() {}

    /**
     * Converts a Shape object to a float array representing a polygon.
     * The method processes any type of Shape, including those with curves
     * and holes. It returns a float array that can be used as a vertex buffer
     * for rendering purposes.
     *
     * @param shape The Shape object to convert.
     * @return A float array representing the vertices of the polygon, or null if the input Shape is empty.
     */
    public static float[] shapeToPolygonFloatArray(Shape shape) {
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
     * Converts a Shape object that represents a single subpath
     * to a float array that can be used as a vertex buffer
     * for rendering purposes.
     *
     * This method assumes the input Shape has only one subpath.
     * If the input Shape has multiple subpaths, only the first
     * one will be processed and the rest will be ignored.
     * 
     * @param singleSubpathShape The Shape object to convert.
     * @return A float array representing the vertices of the polygon, or null if the input Shape is empty.
     */
    public static float[] subpathToPolygonFloatArray(Shape singleSubpathShape){
        // Create a PathIterator with no transform
        PathIterator pi = singleSubpathShape.getPathIterator(new AffineTransform());

        // Store x,y pairs here
        List<Float> vertexList = new ArrayList<>();

        // Temporary buffer for segment coords
        float[] coords = new float[6];

        // Track first/last point to allow closing the polygon
        float startX = 0, startY = 0;
        float lastX  = 0, lastY  = 0;
        boolean started = false;

        while (!pi.isDone()) {
            int segType = pi.currentSegment(coords);

            switch (segType) {
                case PathIterator.SEG_MOVETO:
                    // There's only one subpath, so this should happen once
                    if (started) {
                        // If we unexpectedly see a second MOVETO, log a warning
                        System.out.println("[Warning] Multiple subpaths found in single subpath shape.");
                    }
                    started = true;
                    startX = coords[0];
                    startY = coords[1];
                    lastX  = startX;
                    lastY  = startY;

                    // Add the moveTo point
                    vertexList.add(lastX);
                    vertexList.add(lastY);
                    break;

                case PathIterator.SEG_LINETO:
                    // Append the line-to coordinates
                    lastX = coords[0];
                    lastY = coords[1];
                    vertexList.add(lastX);
                    vertexList.add(lastY);
                    break;

                case PathIterator.SEG_CLOSE:
                    // If not already closed, close it by re-adding the start
                    if (lastX != startX || lastY != startY) {
                        vertexList.add(startX);
                        vertexList.add(startY);
                    }
                    break;

                default:
                    // There are curves (SEG_QUADTO, SEG_CUBICTO) due to unflattened shape
                    // Ignore them
                    break;
            }

            pi.next();
        }

        // If nothing was added, return null
        if (vertexList.isEmpty()) {
            return null;
        }

        // Convert to float[]
        float[] arr = new float[vertexList.size()];
        for (int i = 0; i < vertexList.size(); i++) {
            arr[i] = vertexList.get(i);
        }
        return arr;
    }

    /**
     * Converts a Shape with multiple subpaths into a list of float arrays, each
     * representing a polygon.
     * 
     * The method first flattens the shape to a specified flatness, then iterates
     * over the PathIterator of the flattened shape. Each time there is a SEG_MOVETO,
     * it starts building a new subpath in a temporary GeneralPath. Then it adds all
     * subsequent SEG_LINETO and SEG_CLOSE segments until the next SEG_MOVETO.
     * 
     * Finally, each subpath is converted to a float array using the
     * subpathToPolygonFloatArray method.
     * 
     * If the input shape is empty, an empty list is returned.
     * 
     * @param multiSubpathShape The Shape to convert
     * @return A list of float arrays, each representing a polygon
     */
    public static List<float[]> shapeToSubpathPolygons(Shape multiSubpathShape) {
        List<float[]> result = new ArrayList<>();
        float flatness = 0.25f;

        
        // Iterate over shape's PathIterator
        // Each time there is a SEG_MOVETO, start building a new subpath
        // in a temporary GeneralPath. Then add all subsequent SEG_LINETO
        // and SEG_CLOSE segments until the next SEG_MOVETO.
        
        PathIterator pi = multiSubpathShape.getPathIterator(new AffineTransform(), flatness);
        GeneralPath currentPath = null;
        
        float[] coords = new float[6];
        boolean inSubpath = false;
        
        while (!pi.isDone()) {
            int segType = pi.currentSegment(coords);
            
            switch (segType) {
                case PathIterator.SEG_MOVETO:
                    // If  in a subpath already, it means this is a new subpath
                    // convert the old one to float[].
                    if (inSubpath && currentPath != null) {
                        result.add(subpathToPolygonFloatArray(currentPath));
                    }
                    // Start subpath
                    currentPath = new GeneralPath();
                    currentPath.moveTo(coords[0], coords[1]);
                    inSubpath = true;
                    break;
                    
                case PathIterator.SEG_LINETO:
                    if (currentPath != null) {
                        currentPath.lineTo(coords[0], coords[1]);
                    }
                    break;
                    
                case PathIterator.SEG_CLOSE:
                    if (currentPath != null) {
                        currentPath.closePath();
                    }
                    break;
                    
                case PathIterator.SEG_QUADTO:
                case PathIterator.SEG_CUBICTO:
                    // In case flatness hasnt happened
                    // For simplicity, just call the corresponding 
                    // curve method on currentPath
                    System.out.println("[Warning] Unflattened subpath");
                    if (currentPath != null) {
                        if (segType == PathIterator.SEG_QUADTO) {
                            currentPath.quadTo(coords[0], coords[1], coords[2], coords[3]);
                        } else {
                            currentPath.curveTo(coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]);
                        }
                    }
                    break;
                    
                default:
                    break;
            }
            
            pi.next();
        }
        
        // If there is a subpath in progress, convert it
        if (inSubpath && currentPath != null) {
            result.add(subpathToPolygonFloatArray(currentPath));
        }
        
        return result;
    }
    
}
