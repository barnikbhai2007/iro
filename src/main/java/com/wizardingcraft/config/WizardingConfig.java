package com.wizardingcraft.config;

/**
 * Settings from {@code config/wizardingcraft.json}.
 *
 * <p>Gameplay settings are read by the server. {@code spellParticleDensity} is read by each client.
 *
 * @param shoreshatterBlockDamage        whether the Shoreshatter spell breaks blocks
 * @param allowForbiddenSpellsInSurvival whether non-creative players may cast forbidden spells
 * @param spellParticleDensity           particle budget for spell effects
 * @param enableSpellClash               whether opposing bolts lock into a clash when they meet
 * @param galeballMatchDurationSeconds   length of a match, not counting Last Light
 */
public record WizardingConfig(
        BlockDamage shoreshatterBlockDamage,
        boolean allowForbiddenSpellsInSurvival,
        ParticleDensity spellParticleDensity,
        boolean enableSpellClash,
        int galeballMatchDurationSeconds) {

    public static final int MIN_MATCH_SECONDS = 60;
    public static final int MAX_MATCH_SECONDS = 3600;

    public static final WizardingConfig DEFAULT = new WizardingConfig(
            new BlockDamage(false, true),
            true,
            ParticleDensity.HIGH,
            true,
            300);

    /** Block damage inside the academy grounds and everywhere else. */
    public record BlockDamage(boolean insideAcademy, boolean outsideAcademy) {
    }
}
