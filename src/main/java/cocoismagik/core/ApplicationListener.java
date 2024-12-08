package cocoismagik.core;

import com.badlogic.gdx.Game;

public class ApplicationListener extends Game {
    @Override
    public void create() {
        // Set the initial screen for this application to be the MainMenuScreen.
        // This method is called when the application is first created.
        // The setScreen method is a part of the Game class that allows switching between different screens.
        // MainMenuScreen is likely a custom screen that you have defined elsewhere in your application.
        setScreen(new MainMenuScreen());
    }
}
