package com.wizardingcraft.client.input;

import com.wizardingcraft.client.render.entity.CastingPose;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.network.payload.ReleaseSpellPayload;
import com.wizardingcraft.network.payload.ScrollSpellPayload;
import com.wizardingcraft.spell.CastMode;
import com.wizardingcraft.spell.SpellAims;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellFocus;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Casts with the use key. Pressing it casts the selected spell, and letting go ends one that was being held.
 *
 * <p>Doors still open and villagers still trade: a click only becomes a spell once the block or creature
 * under the crosshair has turned it down, or if the spell was made for exactly that, see {@link SpellAims}.
 */
public final class WandInput {
    /** Whether this press of the key has been used for a spell. The game repeats a click while the key is down. */
    private static boolean spent;
    private static @Nullable SpellDefinition held;

    private WandInput() {
    }

    public static void register() {
        // In single player the server shares these events, on a thread of its own.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient ? click(player, hand, SpellAims.isMeantFor(ClientWizardState.selectedSpell(), entity)) : ActionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) ->
                world.isClient ? click(player, hand, SpellAims.isMeantFor(ClientWizardState.selectedSpell(), world, hit.getBlockPos())) : ActionResult.PASS);
        UseItemCallback.EVENT.register(WandInput::useItem);
    }

    private static TypedActionResult<ItemStack> useItem(PlayerEntity player, World world, Hand hand) {
        ActionResult result = world.isClient ? click(player, hand, true) : ActionResult.PASS;
        return new TypedActionResult<>(result, player.getStackInHand(hand));
    }

    /** CONSUME tells the game that the click is dealt with: nothing is sent and the hand stays where it is. */
    private static ActionResult click(PlayerEntity player, Hand hand, boolean casts) {
        if (spent) {
            return ActionResult.CONSUME;
        }
        ItemStack wand = player.getStackInHand(hand);
        if (!casts || player.isSpectator() || !(wand.getItem() instanceof SpellFocus) || !ClientPlayNetworking.canSend(CastSpellPayload.ID)) {
            return ActionResult.PASS;
        }
        spent = true;
        SpellDefinition spell = ClientWizardState.selectedSpell();
        ClientPlayNetworking.send(new CastSpellPayload(spell.id(), player.getRotationVector()));
        if (spell.mode() != CastMode.TAP) {
            held = spell;
        } else if (ClientWizardState.canCast(spell, wand)) {
            CastingPose.flick(player.getId());
        }
        return ActionResult.CONSUME;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }
        if (!client.options.useKey.isPressed() || client.currentScreen != null || !player.isAlive() || wandOf(player).isEmpty()) {
            if (held != null) {
                ClientPlayNetworking.send(new ReleaseSpellPayload(player.getRotationVector()));
                held = null;
            }
            spent = false;
        }
        while (WizardKeybinds.NEXT_FAVORITE.wasPressed()) {
            stepThroughFavorites(client, player, 1);
        }
    }

    /**
     * The mouse wheel turned while no menu was open.
     *
     * @return whether that meant something to a spell, so that the hotbar should stay as it is
     */
    public static boolean scroll(MinecraftClient client, int steps) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isSpectator() || steps == 0) {
            return false;
        }
        if (SpellWheel.isOpen()) {
            SpellWheel.turnPage();
            return true;
        }
        if (held == SpellCatalog.DRIFTGRASP) {
            ClientPlayNetworking.send(new ScrollSpellPayload(steps));
            return true;
        }
        if (client.options.sneakKey.isPressed() && !wandOf(player).isEmpty()) {
            stepThroughFavorites(client, player, -steps);
            return true;
        }
        return false;
    }

    private static void stepThroughFavorites(MinecraftClient client, ClientPlayerEntity player, int steps) {
        if (!wandOf(player).isEmpty()) {
            SpellWheel.choose(client, ClientWizardState.neighbor(steps));
        }
    }

    /** The wand somebody would cast with: the one in their main hand, or else the one in the other. */
    public static ItemStack wandOf(LivingEntity holder) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = holder.getStackInHand(hand);
            if (stack.getItem() instanceof SpellFocus) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static void reset() {
        spent = false;
        held = null;
    }
}
