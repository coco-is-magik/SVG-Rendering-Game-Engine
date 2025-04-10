package cocoismagik.main;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import cocoismagik.core.ApplicationListener;

public class Main {
    public static void main(String[] args) {
        // Configure and launch the application
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Untitled Game");
        //config.setWindowedMode(800, 600);
        new Lwjgl3Application(new ApplicationListener(), config);
    }
}