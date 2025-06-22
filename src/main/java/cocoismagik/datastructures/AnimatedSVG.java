package cocoismagik.datastructures;

import java.io.IOException;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import cocoismagik.fileops.AnimFileUtils;

public class AnimatedSVG {

    private final String rawContent;

    public AnimatedSVG(String path) throws IOException, IllegalArgumentException {
        FileHandle svgFile = Gdx.files.internal(path);
        // Read the SVG file content into a string
        this.rawContent = svgFile.readString();
        System.out.println("[Info] Validating animation: " + path);
        AnimFileUtils.validateAnimation(this.rawContent);
    }

    public String getRawContent() {
        return rawContent;
    }
    
}
