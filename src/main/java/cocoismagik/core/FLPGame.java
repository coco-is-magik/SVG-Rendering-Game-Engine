package cocoismagik.core;

import com.badlogic.gdx.Game;

public class FLPGame extends Game {
    @Override
    public void create() {
        setScreen(new MainMenuScreen());
    }
}
