package com.wizardingcraft.post;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

/**
 * A puffin that is too far up to be seen.
 *
 * @param puffin  everything it is
 * @param parcel  what it carries, or nothing
 * @param sender  who sent it, and where it belongs
 * @param to      where it goes. On the way home that is its sender
 * @param landsAt world time of the overworld at which it comes down again
 */
public record PostFlight(NbtCompound puffin, ItemStack parcel, PostAddress sender, PostAddress to, long landsAt) {
    public static final Codec<PostFlight> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NbtCompound.CODEC.fieldOf("puffin").forGetter(PostFlight::puffin),
            ItemStack.OPTIONAL_CODEC.fieldOf("parcel").forGetter(PostFlight::parcel),
            PostAddress.CODEC.fieldOf("sender").forGetter(PostFlight::sender),
            PostAddress.CODEC.fieldOf("to").forGetter(PostFlight::to),
            Codec.LONG.fieldOf("lands_at").forGetter(PostFlight::landsAt)
    ).apply(instance, PostFlight::new));

    public boolean isGoingHome() {
        return to.equals(sender);
    }

    /** The same puffin with the same parcel, on its way back. */
    PostFlight turnedBack(long newLandsAt) {
        return new PostFlight(puffin, parcel, sender, sender, newLandsAt);
    }

    PostFlight delayed(long newLandsAt) {
        return new PostFlight(puffin, parcel, sender, to, newLandsAt);
    }
}
