package cocoismagik.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.*;   // NanoVG OpenGL 3 context methods

import org.lwjgl.nanovg.NVGColor;


public class MainMenuScreen extends ScreenAdapter {

    private long vg;  // NanoVG context
    private NVGColor color;

    @Override
    public void show() {
        // Initialize NanoVG
        vg = nvgCreate(NVG_ANTIALIAS | NVG_STENCIL_STROKES);
        if (vg == 0) {
            throw new RuntimeException("Failed to initialize NanoVG!");
        }

        color = NVGColor.create();
    }

    @Override
    public void render(float delta) {
        // Clear the screen
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_STENCIL_BUFFER_BIT);

        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();

        // Start NanoVG frame
        nvgBeginFrame(vg, width, height, 1);

        // Render the button
        renderButton(vg, width / 2f - 100, height / 2f - 25, 200, 50);

        // End the NanoVG frame
        nvgEndFrame(vg);

        // Check for mouse click
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (isButtonClicked(width / 2f - 100, height / 2f - 25, 200, 50)) {
                System.out.println("Hello World!");
            }
        }
    }

    private void renderButton(long vg, float x, float y, float width, float height) {
        nvgSave(vg);

        // Draw button background
        nvgBeginPath(vg);
        nvgRect(vg, x, y, width, height);
        nvgRGBAf(1.0f, 0.0f, 0.0f, 1.0f, color);
        nvgFillColor(vg, color);
        nvgFill(vg);

        // Draw button text
        nvgRGBAf(1.0f, 1.0f, 1.0f, 1.0f, color);
        nvgFillColor(vg, color);
        nvgTextAlign(vg, NVG_ALIGN_CENTER | NVG_ALIGN_MIDDLE);
        nvgFontSize(vg, 24f);
        nvgText(vg, x + width / 2f, y + height / 2f, "Click Me");

        nvgRestore(vg);
    }

    private boolean isButtonClicked(float x, float y, float width, float height) {
        float mouseX = Gdx.input.getX();
        float mouseY = Gdx.graphics.getHeight() - Gdx.input.getY();  // Flip Y-axis

        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public void dispose() {
        nvgDelete(vg);  // Clean up NanoVG context
    }
}

