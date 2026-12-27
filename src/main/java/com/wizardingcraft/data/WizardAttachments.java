package com.wizardingcraft.data;

import com.wizardingcraft.WizardingCraft;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Data the mod stores on vanilla objects through Fabric's Data Attachment API. */
public final class WizardAttachments {
    /**
     * Saved with the player and kept through death.
     *
     * <p>Newer Fabric API versions prefer another way to build this, but {@code builder()} is the only
     * one that also exists in 0.104, the oldest version the mod supports.
     */
    @SuppressWarnings("deprecation")
    public static final AttachmentType<WizardData> WIZARD_DATA = AttachmentRegistry.<WizardData>builder()
            .initializer(WizardData::createDefault)
            .persistent(WizardData.CODEC)
            .copyOnDeath()
            .buildAndRegister(WizardingCraft.id("wizard_data"));

    private WizardAttachments() {
    }

    /** Loads this class, so the type above exists before any world does. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Storing player data as {}", WIZARD_DATA.identifier());
    }
}
