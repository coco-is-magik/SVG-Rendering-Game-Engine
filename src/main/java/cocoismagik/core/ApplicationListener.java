package cocoismagik.core;

import com.badlogic.gdx.Game;

public class ApplicationListener extends Game {
    @Override
    public void create() {
        setScreen(new MainMenuScreen());
    }
}
