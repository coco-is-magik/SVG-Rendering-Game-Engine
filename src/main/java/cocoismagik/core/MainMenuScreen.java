package cocoismagik.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;


public class MainMenuScreen extends ScreenAdapter {

    private ShaderProgram shader;

    @Override
    public void show() {
        // Initialize resources
        ShaderProgram.pedantic = false; // Disable strict validation
        shader = new ShaderProgram(
            Gdx.files.internal("shaders/path_vertex.glsl"),
            Gdx.files.internal("shaders/path_fragment.glsl")
        );

        if (!shader.isCompiled()) {
            Gdx.app.error("PathRenderingScreen", "Shader compilation failed:\n" + shader.getLog());
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0, 0, 0, 1); // Set background color
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); // Clear screen

        shader.bind();  // Activate the shader program
    }

    @Override
    public void resize(int width, int height) {
        Gdx.app.log("PathRenderingScreen", "Resized to " + width + "x" + height);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        shader.dispose();  // Free shader resources
    }
}

