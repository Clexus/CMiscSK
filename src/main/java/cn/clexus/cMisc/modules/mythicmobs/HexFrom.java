package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.core.skills.placeholders.types.GeneralPlaceholder;

public class HexFrom implements GeneralPlaceholder {
    @Override
    public String apply(String string) {
        int intColor = 0;
        try{
            intColor = Integer.parseInt(string);
        }catch (Exception ignore){}
        return String.format("%06X", intColor);
    }
}
