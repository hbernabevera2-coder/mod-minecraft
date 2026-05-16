package com.slayframe;

import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {

    public static final Identifier AURA_ID = Identifier.of("slayframe", "kill.aura");
    public static final SoundEvent AURA = SoundEvent.of(AURA_ID);

    private ModSounds() {}
}
