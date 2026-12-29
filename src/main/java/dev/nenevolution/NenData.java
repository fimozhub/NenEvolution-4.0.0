package dev.nenevolution;

import dev.nenevolution.core.Career;
import dev.nenevolution.core.Nen;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Saved Nen state of a player. */
public final class NenData implements INBTSerializable<CompoundTag> {
    public final Nen nen = new Nen();
    public boolean metMentor;
    public final Career career = new Career();
    /** Not saved: where the player stood on the last tick. */
    public double lastX, lastZ;

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag t = new CompoundTag();
        t.putInt("stage", nen.stage.ordinal());
        t.putBoolean("lesson", nen.lesson);
        t.putInt("progress", nen.progress);
        t.putDouble("aura", nen.aura);
        t.putInt("type", nen.type);
        t.putInt("selected", nen.selected);
        t.putBoolean("metMentor", metMentor);
        t.putInt("exam", career.exam);
        t.putInt("kills", career.kills);
        t.putDouble("run", career.run);
        t.putInt("floor", career.floor);
        t.putLong("jenny", career.jenny);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag t) {
        nen.stage = Nen.Stage.values()[Math.floorMod(t.getInt("stage"), Nen.Stage.values().length)];
        nen.lesson = t.getBoolean("lesson");
        nen.progress = t.getInt("progress");
        nen.aura = t.contains("aura") ? t.getDouble("aura") : Nen.MAX_AURA;
        nen.type = t.contains("type") ? t.getInt("type") : -1;
        nen.selected = Math.floorMod(t.getInt("selected"), dev.nenevolution.core.Ability.values().length);
        metMentor = t.getBoolean("metMentor");
        career.exam = t.getInt("exam");
        career.kills = t.getInt("kills");
        career.run = t.getDouble("run");
        career.floor = Math.max(1, t.getInt("floor"));
        career.jenny = t.getLong("jenny");
    }
}
