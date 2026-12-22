package net.he;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class SwapConfig {
    public String token = "";
    public boolean autoOpenOnPause = true;
    public boolean lastSwapOk = false;
    public String lastSwapMessage = "";

    private static final Path FILE = Paths.get("config", "he_account_swapper.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SwapConfig INSTANCE;

    public static SwapConfig get() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                INSTANCE = GSON.fromJson(Files.readString(FILE), SwapConfig.class);
            } else {
                INSTANCE = new SwapConfig();
            }
        } catch (Exception e) {
            INSTANCE = new SwapConfig();
        }
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (Exception ignored) {}
    }
}
