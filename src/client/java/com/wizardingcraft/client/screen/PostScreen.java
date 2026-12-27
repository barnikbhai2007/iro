package com.wizardingcraft.client.screen;

import com.wizardingcraft.network.payload.OpenPostPayload;
import com.wizardingcraft.network.payload.SendPostPayload;
import com.wizardingcraft.post.PostAddress;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.List;

/** Where the puffin is to take what the player holds in their hand. */
public final class PostScreen extends ParchmentListScreen<PostAddress> {
    private final OpenPostPayload post;

    public PostScreen(OpenPostPayload post) {
        super(Text.translatable("post.wizardingcraft.title"));
        this.post = post;
    }

    @Override
    protected List<PostAddress> entries() {
        return post.addresses();
    }

    @Override
    protected Text emptyText() {
        return Text.translatable("post.wizardingcraft.nobody");
    }

    @Override
    protected Text label(PostAddress address) {
        return address.displayName();
    }

    @Override
    protected Text note(PostAddress address) {
        return Text.translatable(address.person() ? "post.wizardingcraft.person" : "post.wizardingcraft.well");
    }

    @Override
    protected boolean canChoose(PostAddress address) {
        return true;
    }

    @Override
    protected void choose(PostAddress address) {
        play(SoundEvents.ENTITY_PARROT_FLY, 1.0F, 1.0F);
        ClientPlayNetworking.send(new SendPostPayload(post.puffin(), address.id()));
    }

    /** What is about to be sent. */
    @Override
    protected ItemStack ornament() {
        return client == null || client.player == null ? ItemStack.EMPTY : client.player.getMainHandStack();
    }
}
