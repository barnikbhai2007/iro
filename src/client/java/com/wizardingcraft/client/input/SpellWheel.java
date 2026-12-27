package com.wizardingcraft.client.input;

import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellPage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The spell wheel while its key is held down. The mouse moves a pointer in it instead of the camera, and
 * letting go chooses whatever it points at. It is not a menu, so the player keeps walking.
 */
public final class SpellWheel {
    public static final int SLOTS = 10;
    /** Closer to the middle than this, the pointer means nothing in particular. */
    private static final double DEAD_ZONE = 16.0;
    private static final double REACH = 60.0;
    private static final double MOUSE_SPEED = 0.5;
    private static final float UNFOLD = 0.45F;

    private static boolean open;
    /** Set once this press of the key has done its work, so that nothing more happens until it is let go. */
    private static boolean done;
    private static SpellPage page = SpellPage.DUEL;
    private static double pointerX;
    private static double pointerY;
    private static float unfolded;
    private static float previouslyUnfolded;

    private SpellWheel() {
    }

    /** Runs before the game reads its own keys, so that clicks meant for the wheel never reach it. */
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        boolean wanted = WizardKeybinds.SPELL_WHEEL.isPressed() && player != null && client.currentScreen == null
                && player.isAlive() && !player.isSpectator();
        if (!wanted) {
            if (open && player != null && client.currentScreen == null) {
                takeHovered(client);
            }
            open = false;
            done = false;
        } else if (!open && !done) {
            tryToOpen(client, player);
        }
        if (open) {
            readClicks(client);
        }
        previouslyUnfolded = unfolded;
        unfolded = open ? unfolded + (1.0F - unfolded) * UNFOLD : unfolded * (1.0F - UNFOLD);
        if (!open && unfolded < 0.02F) {
            unfolded = 0.0F;
        }
    }

    private static void tryToOpen(MinecraftClient client, ClientPlayerEntity player) {
        if (WandInput.wandOf(player).isEmpty()) {
            done = true;
            player.sendMessage(Text.translatable("wheel.wizardingcraft.no_wand").formatted(Formatting.GRAY), true);
            return;
        }
        open = true;
        page = ClientWizardState.selectedSpell().page();
        pointerX = 0.0;
        pointerY = 0.0;
        play(client, SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, 1.2F);
    }

    private static void readClicks(MinecraftClient client) {
        boolean chosen = drain(client.options.attackKey);
        if (drain(client.options.useKey)) {
            SpellDefinition spell = hovered();
            if (spell != null && ClientWizardState.knows(spell.id())) {
                boolean favorite = !ClientWizardState.isFavorite(spell);
                ClientWizardState.setFavorite(spell, favorite);
                play(client, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7F, favorite ? 1.6F : 0.9F);
            }
        }
        if (chosen) {
            takeHovered(client);
            open = false;
            done = true;
        }
    }

    /** Takes all clicks of a key away from the game. */
    private static boolean drain(KeyBinding key) {
        boolean clicked = false;
        while (key.wasPressed()) {
            clicked = true;
        }
        key.setPressed(false);
        return clicked;
    }

    private static void takeHovered(MinecraftClient client) {
        SpellDefinition spell = hovered();
        if (spell != null) {
            choose(client, spell);
        }
    }

    /** Takes a spell in hand, or rattles the lock if the player has not learned it. */
    static void choose(MinecraftClient client, SpellDefinition spell) {
        if (!ClientWizardState.knows(spell.id())) {
            play(client, SoundEvents.BLOCK_CHEST_LOCKED, 0.6F, 1.3F);
        } else if (spell != ClientWizardState.selectedSpell()) {
            ClientWizardState.select(spell);
            play(client, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.35F, 1.1F);
            play(client, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.4F, 1.5F);
        }
    }

    private static void play(MinecraftClient client, SoundEvent sound, float volume, float pitch) {
        client.getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
    }

    /** @return whether the wheel took this mouse movement, so that the camera should stay still */
    public static boolean movePointer(double x, double y) {
        if (!open) {
            return false;
        }
        pointerX += x * MOUSE_SPEED;
        pointerY += y * MOUSE_SPEED;
        double distance = Math.sqrt(pointerX * pointerX + pointerY * pointerY);
        if (distance > REACH) {
            pointerX *= REACH / distance;
            pointerY *= REACH / distance;
        }
        return true;
    }

    static void turnPage() {
        page = page.other();
        play(MinecraftClient.getInstance(), SoundEvents.ITEM_BOOK_PAGE_TURN, 0.7F, 1.0F);
    }

    public static boolean isOpen() {
        return open;
    }

    /** 0 while it is shut and 1 once it is fully open. */
    public static float unfolded(float tickDelta) {
        return MathHelper.lerp(tickDelta, previouslyUnfolded, unfolded);
    }

    public static SpellPage page() {
        return page;
    }

    public static boolean isPointing() {
        return pointerX * pointerX + pointerY * pointerY > DEAD_ZONE * DEAD_ZONE;
    }

    /** The way the pointer points, clockwise from the top in radians. */
    public static double pointerAngle() {
        return Math.atan2(pointerX, -pointerY);
    }

    /** The slot under the pointer, counted clockwise from the top, or -1. */
    public static int hoveredSlot() {
        return isPointing() ? Math.floorMod(Math.round(pointerAngle() / (Math.PI * 2.0) * SLOTS), SLOTS) : -1;
    }

    public static @Nullable SpellDefinition hovered() {
        int slot = hoveredSlot();
        List<SpellDefinition> spells = SpellCatalog.onPage(page);
        return slot >= 0 && slot < spells.size() ? spells.get(slot) : null;
    }

    public static void reset() {
        open = false;
        done = false;
        unfolded = 0.0F;
        previouslyUnfolded = 0.0F;
    }
}
