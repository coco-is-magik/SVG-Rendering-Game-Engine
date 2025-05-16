package cocoismagik.fileops;

import cocoismagik.datastructures.ColoredMesh;
import cocoismagik.datastructures.ColoredMeshes;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Matrix4;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGException;
import com.kitfox.svg.SVGUniverse;
import java.awt.geom.Rectangle2D;
import java.io.StringReader;
import java.net.URI;
import java.util.List;

public class SVGAssetLoader {

    private SVGAssetLoader(){}

    /**
     * Loads an SVG asset into a list of meshes and adds it to the master list
     * of colored meshes.
     * 
     * @param svgPath The path to the SVG asset, relative to the assets directory
     */
    public static ColoredMeshes loadSvgAsset(String svgPath) {
        // Attempt to load the SVG file
        try {
            // Get a file handle to the SVG file located in the assets directory
            //FileHandle svgFile = Gdx.files.internal("assets/basic_test.svg");
            FileHandle svgFile = Gdx.files.internal(svgPath);
            // Read the SVG file content into a string
            String svgContent = svgFile.readString();
            //Validate the SVG content
            svgContent = SVGUtils.validateSvg(svgContent);

            // Create an SVGUniverse to manage the SVG diagrams
            SVGUniverse universe = new SVGUniverse();
            // Load the SVG content into the universe and get a URI reference
            URI svgURI = universe.loadSVG(new StringReader(svgContent), "inlineSVG");
            // Retrieve the SVG diagram using the URI
            SVGDiagram diagram = universe.getDiagram(svgURI);

            // Check if the diagram was successfully loaded
            if (diagram == null) {
                // Log an error message if the SVG diagram failed to load
                Gdx.app.error("MainMenuScreen", "Failed to load SVG diagram.");
            } else {
                // Get the viewbox or height/width
                Matrix4 projMatrix = getProjMatrix(diagram);

                // Convert the loaded SVG diagram into a list of meshes
                List<ColoredMesh> meshList;
                try{
                    meshList = MeshConverter.SVGDiagramToColoredMeshes(diagram);
                } catch (Exception e){
                    e.printStackTrace();
                    throw new Exception("[Error] Converting SVG diagram to colored mesh: " + e.getMessage());
                }
                return new ColoredMeshes(projMatrix, meshList);
                //WheresAllTheData.coloredMeshesAdd(new ColoredMeshes(projMatrix, meshList));
            }
        } catch (Exception e) {
            // Log any exceptions that occur during the SVG loading process
            //e.printStackTrace();
            Gdx.app.error("MainMenuScreen", "Error loading SVG: " + e.getMessage());
        }
        return null;
    }

    /**
     * Given an SVG diagram, retrieve its viewbox and create a projection matrix from it.
     * The projection matrix is used to position the vertices of the mesh in the correct
     * location on the screen.
     * @param diagram The SVG diagram
     * @return The projection matrix for the diagram
     * @throws SVGException If there is an issue with the SVG diagram
     */
    private static Matrix4 getProjMatrix(SVGDiagram diagram) throws SVGException{
        Matrix4 returnMatrix4;

        // Get the viewbox from the SVG diagram
        Rectangle2D viewRect = diagram.getViewRect();
        // If the viewbox is present, convert it into a projection matrix
        if (viewRect != null) {
            // Get the coordinates of the viewbox
            float x = (float) viewRect.getX();
            float y = (float) viewRect.getY();
            float width = (float) viewRect.getWidth();
            float height = (float) viewRect.getHeight();

            // LibGDX uses a different coordinate system than SVG Salamander
            // LibGDX uses a coordinate system where the origin is at the bottom left,
            // while SVG Salamander uses a coordinate system where the origin is at the top left
            // So, we need to flip the y-coordinate
            // Also, the width and height in the viewbox are in the SVG coordinate system,
            // so we need to flip the height as well
            // The setToOrtho2D method takes the arguments (x, y, width, height),
            // where (x, y) is the bottom left of the viewbox
            // and (width, height) is the size of the viewbox
            returnMatrix4 = new Matrix4().setToOrtho2D(x, y + height, width, -height);
        } else {
            // Log this
            System.out.println("[Warning] No viewbox found in SVG diagram.");
            // If there is no viewbox, use the width and height of the diagram
            // This is a fallback, so that the diagram is still rendered, but will not be
            // positioned correctly on the screen
            float width = diagram.getWidth();
            float height = diagram.getHeight();
            returnMatrix4 = new Matrix4().setToOrtho2D(0, 0, width, height);
        }

        System.out.println("[Info] Viewbox: " + viewRect);
        return returnMatrix4;
    }
}
