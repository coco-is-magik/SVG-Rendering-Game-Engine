package cocoismagik.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import cocoismagik.rendering.CustomSVGOperator;


public class MainMenuScreen extends ScreenAdapter {

    String testPath = "assets/basic_test.svg";
    String placeholderPath = "assets/PlaceholderButton24x96.svg";

    @Override
    public void show() {
        // Setup shader
        CustomSVGOperator.setupShader();

        // Load assets
        CustomSVGOperator.loadSvgAsset(testPath);
        //CustomSVGOperator.loadSvgAsset(placeholderPath);

        // Adjust the projection matrix
        CustomSVGOperator.adjustProjectionMatrix();
    }

    @Override
    public void render(float delta) {
        CustomSVGOperator.renderTasks(delta);

        // Game Logic
    }

    @Override
    public void resize(int width, int height) {
        // Log a message indicating that the screen has been resized
        // This is useful for debugging purposes to ensure that the resize
        // method is being called with the expected dimensions
        Gdx.app.log("MainMenuScreen", "Resized to " + width + "x" + height);

        // Update the projection matrix
        CustomSVGOperator.adjustProjectionMatrix();
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {}

    @Override
    public void dispose() {
        // Deallocate the shader
        CustomSVGOperator.deallocateShader();

        // Clear the list of meshes
        CustomSVGOperator.clearMeshes();
    }
}

