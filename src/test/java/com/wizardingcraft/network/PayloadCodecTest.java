package com.wizardingcraft.network;

import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.galeball.MatchAnnouncement;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.house.House;
import com.wizardingcraft.mana.ManaFlow;
import com.wizardingcraft.network.payload.BroomControlPayload;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.network.payload.FavoriteSpellPayload;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.MatchHudPayload;
import com.wizardingcraft.network.payload.ReleaseSpellPayload;
import com.wizardingcraft.network.payload.ScrollSpellPayload;
import com.wizardingcraft.network.payload.SelectSpellPayload;
import com.wizardingcraft.network.payload.SkyMoodPayload;
import com.wizardingcraft.network.payload.SortingChoicePayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import com.wizardingcraft.network.payload.TidewellTravelPayload;
import com.wizardingcraft.showcase.CinematicMood;
import com.wizardingcraft.spell.RuneCircle;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Sends every packet through its codec and checks it arrives unchanged, with no bytes left over. */
class PayloadCodecTest {
    @BeforeAll
    static void startMinecraft() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
    }

    private static RegistryByteBuf buffer() {
        return new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    }

    private static <T> T roundTrip(PacketCodec<RegistryByteBuf, T> codec, T payload) {
        RegistryByteBuf buf = buffer();
        codec.encode(buf, payload);
        T received = codec.decode(buf);
        assertEquals(0, buf.readableBytes(), "unread bytes");
        assertEquals(payload, received);
        return received;
    }

    @Test
    void clientToServer() {
        roundTrip(CastSpellPayload.CODEC, new CastSpellPayload(SpellCatalog.FOGSTEP.id(), new Vec3d(0.1, -0.2, 0.97)));
        roundTrip(ReleaseSpellPayload.CODEC, new ReleaseSpellPayload(new Vec3d(-0.6, 0.0, 0.8)));
        roundTrip(ScrollSpellPayload.CODEC, new ScrollSpellPayload(-3));
        roundTrip(FavoriteSpellPayload.CODEC, new FavoriteSpellPayload(SpellCatalog.SQUALL.id(), true));
        roundTrip(SelectSpellPayload.CODEC, new SelectSpellPayload(SpellCatalog.SQUALL.id()));
        roundTrip(BroomControlPayload.CODEC, new BroomControlPayload(new BroomInput(-12.5F, 170.0F, 1.0F, true, false)));
        roundTrip(SortingChoicePayload.CODEC, new SortingChoicePayload(List.of(0, 1, 2, 3, 0)));
        roundTrip(TidewellTravelPayload.CODEC, new TidewellTravelPayload(UUID.randomUUID()));
    }

    @Test
    void serverToClient() {
        WizardData data = WizardData.createDefault()
                .withHouse(House.BRIAR)
                .withSpellsLearned(SpellCatalog.allIds())
                .withFavoriteSpells(List.of(SpellCatalog.UNHAND.id(), SpellCatalog.SQUALL.id()))
                .withBoundBroom(Optional.of(UUID.randomUUID()))
                .afterCast(SpellCatalog.UNHAND.id(), 15.0F, 40, 500L);
        SyncWizardDataPayload sync = roundTrip(SyncWizardDataPayload.CODEC,
                SyncWizardDataPayload.of(data, new ManaFlow(12, 0.6F), Map.of(House.BRIAR, 120, House.TIDE, 999_999), 510L));
        assertEquals(new SyncWizardDataPayload.Cooldown(30, 40), sync.cooldowns().get(SpellCatalog.UNHAND.id()));

        roundTrip(SyncWizardDataPayload.CODEC, SyncWizardDataPayload.of(WizardData.createDefault(), ManaFlow.STILL, Map.of(), 0L));

        for (VfxType type : VfxType.values()) {
            roundTrip(SpellVfxPayload.CODEC, SpellVfxPayload.builder(type, new Vec3d(1.5, 64.0, -3.25))
                    .target(new Vec3d(9.0, 65.0, 2.0)).colorsOf(SpellCatalog.THRESHER)
                    .effectId(7).intensity(0.8F).balance(0.3F).ticks(50).build());
        }
        for (RuneCircle circle : RuneCircle.values()) {
            roundTrip(SpellVfxPayload.CODEC, SpellVfxPayload.builder(VfxType.RUNE_CIRCLE, new Vec3d(0.0, 70.0, 0.0)).circle(circle).build());
        }
        for (VfxPoint.Pin pin : VfxPoint.Pin.values()) {
            VfxPoint pinned = new VfxPoint(new Vec3d(4.0, 71.5, -8.0), pin, 1_234, 1.4F);
            roundTrip(SpellVfxPayload.CODEC, SpellVfxPayload.builder(VfxType.BEAM, pinned).target(pinned).build());
        }
        roundTrip(FloatingTextPayload.CODEC, new FloatingTextPayload(new Vec3d(3.5, 66.2, -9.0), Text.literal("14"),
                SpellCatalog.SHORESHATTER.displayName(), 0xFFD23F, 1.7F, 34));
        roundTrip(FloatingTextPayload.CODEC, new FloatingTextPayload(Vec3d.ZERO, Text.literal("+6"), Text.empty(), 0xFFFFFF, 1.0F, 20));
        for (MatchPhase phase : MatchPhase.values()) {
            roundTrip(MatchHudPayload.CODEC, new MatchHudPayload(phase,
                    new MatchHudPayload.Side(House.KILN, 45, Optional.of(Position.GATEKEEPER)), new MatchHudPayload.Side(House.TIDE, 130, Optional.empty()),
                    2_400, 0.75F,
                    Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.GOAL, Optional.of(House.TIDE), 20, "Coral Tidewell"))));
        }
    }

    @Test
    void outOfRangeInputIsPulledBackIntoRange() {
        RegistryByteBuf buf = buffer();
        buf.writeFloat(400.0F).writeFloat(540.0F).writeFloat(Float.NaN).writeBoolean(false).writeBoolean(true);
        assertEquals(new BroomInput(90.0F, -180.0F, 0.0F, false, true), BroomControlPayload.CODEC.decode(buf).input());
    }

    @Test
    void theMoodOfTheSkySurvivesTheTrip() {
        for (CinematicMood mood : CinematicMood.values()) {
            roundTrip(SkyMoodPayload.CODEC, new SkyMoodPayload(Optional.of(mood)));
        }
        roundTrip(SkyMoodPayload.CODEC, new SkyMoodPayload(Optional.empty()));
    }

    @Test
    void oversizedAnswerListsAreRejected() {
        RegistryByteBuf buf = buffer();
        buf.writeVarInt(1_000_000);
        assertThrows(DecoderException.class, () -> SortingChoicePayload.CODEC.decode(buf));
    }
}
