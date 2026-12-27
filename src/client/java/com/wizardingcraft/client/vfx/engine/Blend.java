package com.wizardingcraft.client.vfx.engine;

/** How an effect mixes with the world behind it. Every effect uses some of each. */
public enum Blend {
    /** Ordinary transparency, which keeps its colour even against a bright sky. */
    BODY,
    /** Adds light. Layers pile up to white-hot, which is what makes an effect glow at night. */
    GLOW
}
