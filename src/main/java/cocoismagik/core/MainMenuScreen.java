package cocoismagik.core;

import java.io.StringReader;
import java.net.URI;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGUniverse;
import java.util.List;
import cocoismagik.rendering.CustomSVGOperator;


public class MainMenuScreen extends ScreenAdapter {

    private ShaderProgram shader;
    private SVGDiagram diagram;
    private List<Mesh> meshes; // Store the generated meshes
    private CustomSVGOperator svgOperator;
    private Matrix4 projMatrix; // Declare projMatrix here

    @Override
    public void show() {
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

        // Attempt to load the SVG file
        try {
            // Get a file handle to the SVG file located in the assets directory
            FileHandle svgFile = Gdx.files.internal("assets/basic_test.svg");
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
                // Instantiate a new CustomSVGOperator for SVG to Mesh conversion
                svgOperator = new CustomSVGOperator();
                // Convert the loaded SVG diagram into a list of meshes
                meshes = svgOperator.convertDiagramToMeshes(diagram);
            }
        } catch (Exception e) {
            // Log any exceptions that occur during the SVG loading process
            Gdx.app.error("MainMenuScreen", "Error loading SVG: " + e.getMessage(), e);
        }
    }

    @Override
    public void render(float delta) {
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
            // Loop through each mesh in the list of meshes
            // and render it using the custom shader program
            for (Mesh mesh : meshes) {
                // If your shader just takes a_position, you might not need any uniforms
                // This is because the shader program can get the position of the
                // vertices directly from the mesh.
                mesh.render(shader, GL20.GL_TRIANGLES);
            }
        } else {
            // If the list of meshes is null, then there are no meshes to render
            // In this case, we should probably log an error message
            Gdx.app.error("MainMenuScreen", "Meshes is null");
        }
    }

    @Override
    public void resize(int width, int height) {
        // Log a message indicating that the screen has been resized
        // This is useful for debugging purposes to ensure that the resize
        // method is being called with the expected dimensions
        Gdx.app.log("MainMenuScreen", "Resized to " + width + "x" + height);

        // Define the width and height of the SVG coordinate space
        // These values determine how the SVG content is mapped to the screen
        // The SVG content will be drawn to fit within this width and height
        float svgWidth = 100f;
        float svgHeight = 100f;

        // Create a new orthographic projection matrix
        // An orthographic projection matrix is used to map 2D coordinates to
        // normalized device coordinates (NDC) without perspective distortion.
        // The setToOrtho2D method sets up the matrix to map from 0,0 to svgWidth,svgHeight
        // This means that the top-left corner of the SVG will be at (0,0)
        // and the bottom-right corner will be at (svgWidth,svgHeight)
        projMatrix = new Matrix4().setToOrtho2D(0, 0, svgWidth, svgHeight);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        // When the screen is finished being used, free up any allocated resources
        // This is important to prevent memory leaks and to ensure that the game
        // doesn't crash due to running out of memory
        if (shader != null) {
            // Dispose of the shader program
            // This will free up the allocated memory for the shader
            shader.dispose();
        }
        if (meshes != null) {
            // Iterate through the list of meshes
            for (Mesh m : meshes) {
                // Dispose of each mesh individually
                // This will free up the allocated memory for the mesh
                m.dispose();
            }
        }
    }
}

