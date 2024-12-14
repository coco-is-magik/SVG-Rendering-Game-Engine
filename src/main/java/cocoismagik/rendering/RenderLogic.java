package cocoismagik.rendering;

import cocoismagik.datastructures.ColoredMesh;
import cocoismagik.datastructures.ColoredMeshes;
import cocoismagik.datastructures.WheresAllTheData;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

public class RenderLogic {
    private RenderLogic(){}

    private static ShaderProgram shader;

    /**
     * Initializes the shader program by setting the pedantic mode to false and
     * compiling the vertex and fragment shaders from specified file paths. Logs
     * an error message if the shader compilation fails.
     */
    public static void shaderInitialization() {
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

    /**
     * Disposes of the shader program, freeing up the allocated memory.
     * <p>
     * This method is necessary to prevent memory leaks. If the shader program
     * is not properly disposed of, the allocated memory will not be released
     * until the Java Virtual Machine terminates.
     */
    public static void deallocateShader() {
        if (shader != null) {
            // Dispose of the shader program
            // This will free up the allocated memory for the shader
            shader.dispose();
            shader = null; // Set to null to prevent accidental reuse
        }
    }

    /**
     * Renders the scene by setting the background color, clearing previous content,
     * and drawing all colored meshes using a custom shader program.
     *
     * @param delta The time elapsed since the last frame was rendered, used for animations and time-based updates.
     */
    public static void render(float delta) {
        // Set the screen background color to black
        Gdx.gl.glClearColor(0, 0, 0, 1);

        // Clear the screen of any previous content
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Activate the custom shader program
        shader.bind();

        for (ColoredMeshes meshList : WheresAllTheData.coloredMeshesGet()) {
            // Set the projection matrix uniform inside the shader program
            // This is necessary because the shader program needs to know how
            // to transform the vertices of the mesh into the correct position
            // on the screen.
            shader.setUniformMatrix("u_projTrans", meshList.projMatrix4);

            // Loop through each mesh in the list of meshes
            // and render it using the custom shader program
            for (ColoredMesh cm : meshList.cMeshes) {
                // If your shader just takes a_position, you might not need any uniforms
                // This is because the shader program can get the position of the
                // vertices directly from the mesh.
                shader.setUniformf("u_color", cm.r, cm.g, cm.b, cm.a);
                cm.mesh.render(shader, cm.renderMode);
            }
        }
    }
}
