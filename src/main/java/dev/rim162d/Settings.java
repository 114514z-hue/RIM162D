package dev.rim162d;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

final class Settings {
    private static final ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.DoubleValue damage=b.defineInRange("damage",200d,0,2048);
    static final ForgeConfigSpec.DoubleValue speed=b.defineInRange("speed",3.8,1,8);
    static final ForgeConfigSpec.DoubleValue core=b.defineInRange("coreRadius",2d,0,16);
    static final ForgeConfigSpec.DoubleValue radius=b.defineInRange("radius",6d,0.5,16);
    static final ForgeConfigSpec.IntValue range=b.defineInRange("scanRadius",256,8,320);
    static final ForgeConfigSpec.BooleanValue enemies=b.define("hostiles",true), ender=b.define("endermen",true),
            foreign=b.define("moddedMobs",true), sky=b.define("surfaceOnly",true);
    static final ForgeConfigSpec.ConfigValue<List<? extends String>> allow=list("include"), deny=list("exclude");
    static ForgeConfigSpec.ConfigValue<List<? extends String>> list(String k){
        return b.defineListAllowEmpty(List.of(k), List.<String>of(),o->o instanceof String s && s.matches("[a-z0-9_.-]+:([a-z0-9_./-]+|[*])"));
    }
    static final ForgeConfigSpec SERVER=b.build();
    enum Quality { LOW, MEDIUM, HIGH }
    private static final ForgeConfigSpec.Builder c=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.EnumValue<Quality> quality=c.defineEnum("particles",Quality.MEDIUM);
    static final ForgeConfigSpec CLIENT=c.build();
}

