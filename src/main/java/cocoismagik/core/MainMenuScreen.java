package cocoismagik.core;

import cocoismagik.datastructures.WheresAllTheData;
import cocoismagik.entities.SpriteEntity;
import cocoismagik.rendering.RenderLogic;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;

public class MainMenuScreen extends ScreenAdapter {

    String testPath = "assets/basic_test.svg";
    String placeholderPath = "assets/bitmap.svg";
    String circlesPath = "assets/circles.svg";

    @Override
    public void show() {
        // Setup shader
        RenderLogic.shaderInitialization();

        // Load assets
        //SVGAssetLoader.loadSvgAsset(circlesPath);
        try{
            SpriteEntity test = new SpriteEntity(circlesPath, 0);
            test.scale(0.5f, 1.0f);
            //test.translate(100, 100);
        } catch (IllegalArgumentException e){
            System.out.println(e.getMessage());
        }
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
        WheresAllTheData.clearAll();
    }
}

