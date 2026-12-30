package tb;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    public boolean atacarJugadores = true;
    public boolean atacarHostiles = true;
    public boolean atacarPasivos = false;
    public boolean soloConArma = true;
    public int retrasoMinTicks = 0;
    public int retrasoMaxTicks = 2;
    public List<String> amigos = new ArrayList<>();
    public List<String> servidoresPermitidos = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("triggerbot.json");

    public static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) {
                    if (c.amigos == null) c.amigos = new ArrayList<>();
                    if (c.servidoresPermitidos == null) c.servidoresPermitidos = new ArrayList<>();
                    return c;
                }
            }
            Config c = new Config();
            Files.writeString(FILE, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            System.err.println("[TriggerBot] Error en triggerbot.json: " + e.getMessage());
            return new Config();
        }
    }
}
