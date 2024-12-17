package cocoismagik.core;

import cocoismagik.datastructures.WheresAllTheData;
import cocoismagik.fileops.SVGAssetLoader;
import cocoismagik.rendering.RenderLogic;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;

public class MainMenuScreen extends ScreenAdapter {

    String testPath = "assets/basic_test.svg";
    //String placeholderPath = "assets/PlaceholderButton24x96.svg";
    //String placeholderPath = "assets/PlaceholderButtonNew.svg";
    String placeholderPath = "assets/bitmap.svg";

    @Override
    public void show() {
        // Setup shader
        RenderLogic.shaderInitialization();

        // Load assets
        //SVGAssetLoader.loadSvgAsset(testPath);
        SVGAssetLoader.loadSvgAsset(placeholderPath);
    }

    @Override
    public void render(float delta) {
        RenderLogic.render(delta);

        // Game Logic
    }

    @Override
    public void resize(int width, int height) {
        // Log a message indicating that the screen has been resized
        // This is useful for debugging purposes to ensure that the resize
        // method is being called with the expected dimensions
        Gdx.app.log("MainMenuScreen", "Resized to " + width + "x" + height);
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
        RenderLogic.deallocateShader();

        // Clear the list of meshes
        WheresAllTheData.coloredMeshesClear();
    }
}

