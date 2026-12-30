package nl.horror.stalker.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import nl.horror.stalker.StalkerMod;

public class Jumpscare {
    private static final ResourceLocation IMAGE =
            new ResourceLocation(StalkerMod.ID, "textures/gui/jumpscare.png");
    private static long until;

    public static void start() {
        until = System.currentTimeMillis() + 2000;
        var sounds = Minecraft.getInstance().getSoundManager();
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.GHAST_SCREAM, 0.6F, 1F));
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.ENDERMAN_SCREAM, 0.7F, 1F));
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
        if (System.currentTimeMillis() > until) return;
        int shake = (int) (Math.random() * 12) - 6;
        int size = h + 16;
        g.fill(0, 0, w, h, 0xFF000000);
        g.blit(IMAGE, (w - size) / 2 + shake, shake - 8, size, size, 0F, 0F, 512, 512, 512, 512);
    }
}
