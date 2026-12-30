package tb;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.SwordItem;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ThreadLocalRandom;

public class TriggerBot implements ClientModInitializer {
    private Config config;
    private boolean enabled = false;
    private int wait = -1;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.triggerbot.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.triggerbot"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                enabled = !enabled;
                if (enabled) config = Config.load();
                if (client.player != null) {
                    String msg = "TriggerBot: " + (enabled ? "ON" : "OFF");
                    if (enabled && !serverAllowed(client)) msg += " (servidor no permitido en la config)";
                    client.player.sendMessage(Text.literal(msg), true);
                }
            }
            tick(client);
        });
    }

    private boolean serverAllowed(MinecraftClient client) {
        if (client.isInSingleplayer()) return true;
        ServerInfo server = client.getCurrentServerEntry();
        if (server == null) return false;
        return config.servidoresPermitidos.stream().anyMatch(s -> s.equalsIgnoreCase(server.address));
    }

    private void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.interactionManager == null
                || client.currentScreen != null || client.player.isUsingItem()
                || client.player.isSpectator() || !serverAllowed(client)
                || !(client.crosshairTarget instanceof EntityHitResult hit)
                || !isTarget(hit.getEntity()) || !hasWeapon(client)
                || client.player.getAttackCooldownProgress(0.5f) < 1.0f) {
            wait = -1;
            return;
        }
        if (wait < 0) {
            int min = Math.max(0, config.retrasoMinTicks);
            int max = Math.max(min, config.retrasoMaxTicks);
            wait = ThreadLocalRandom.current().nextInt(min, max + 1);
        }
        if (wait > 0) {
            wait--;
            return;
        }
        client.interactionManager.attackEntity(client.player, hit.getEntity());
        client.player.swingHand(Hand.MAIN_HAND);
        wait = -1;
    }

    private boolean hasWeapon(MinecraftClient client) {
        if (!config.soloConArma) return true;
        Item item = client.player.getMainHandStack().getItem();
        return item instanceof SwordItem || item instanceof AxeItem;
    }

    private boolean isTarget(Entity e) {
        if (!(e instanceof LivingEntity living) || !living.isAlive()) return false;
        if (e instanceof PlayerEntity p) {
            String name = p.getGameProfile().getName();
            return config.atacarJugadores && config.amigos.stream().noneMatch(a -> a.equalsIgnoreCase(name));
        }
        if (e instanceof Monster) return config.atacarHostiles;
        if (e instanceof PassiveEntity) return config.atacarPasivos;
        return false;
    }
}
