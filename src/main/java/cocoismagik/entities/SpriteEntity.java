package cocoismagik.entities;

import java.io.IOException;

public class SpriteEntity extends Entity {

    public SpriteEntity(String assetFilePath, String animationFilePath, int layer) throws IllegalArgumentException, IOException {
        super(assetFilePath, animationFilePath, layer);
    }
    
}
