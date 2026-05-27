package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.core.skills.placeholders.types.GeneralPlaceholder;

public class RandomHex implements GeneralPlaceholder {

    @Override
    public String apply(String string) {
        return String.format("%06X", (int) (Math.random() * 0x1000000));
    }
}
