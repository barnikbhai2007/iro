package com.wizardingcraft.house;

import com.wizardingcraft.block.ColumnPart;
import com.wizardingcraft.block.TideColumnBlock;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Tells a hall full of people how the Houses stand. */
public final class HouseStandings {
    private static final double HEARD_WITHIN = 48.0;
    private static final int COLUMNS_WITHIN = 14;
    private static final int LASTS = 100;

    private HouseStandings() {
    }

    /** All Houses, the leading one first. */
    public static List<House> ranking(HousePointsState points) {
        return Arrays.stream(House.values()).sorted(Comparator.comparingInt(points::total).reversed()).toList();
    }

    public static Text line(HousePointsState points, House house) {
        return Text.translatable("house.wizardingcraft.standing", house.displayName(), points.total(house));
    }

    /** Announces the points to everybody near, and lets each Tide-Column near the lectern show its number. */
    public static void readOut(ServerWorld world, BlockPos lectern) {
        HousePointsState points = HousePointsState.get(world.getServer());
        Vec3d here = Vec3d.ofCenter(lectern);
        MutableText news = Text.translatable("house.wizardingcraft.standings");
        for (House house : ranking(points)) {
            news.append("\n").append(line(points, house));
        }
        for (ServerPlayerEntity player : world.getPlayers(player -> player.squaredDistanceTo(here) < HEARD_WITHIN * HEARD_WITHIN)) {
            player.sendMessage(news);
        }
        for (BlockPos pos : BlockPos.iterateOutwards(lectern, COLUMNS_WITHIN, 4, COLUMNS_WITHIN)) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof TideColumnBlock column && state.get(TideColumnBlock.PART) == ColumnPart.LOWER) {
                House house = column.house();
                Text total = Text.literal(Integer.toString(points.total(house)));
                SpellVfx.broadcast(world, new FloatingTextPayload(Vec3d.ofCenter(pos).add(0.0, 3.2, 0.0), total, house.shortName(),
                        house.lightColor(), 1.2F, LASTS));
            }
        }
        SoundMix.of(SoundEvents.BLOCK_BELL_USE, 1.2F, 1.1F).and(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F, 0.9F)
                .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2F, 0.7F).playAt(world, here);
    }
}
