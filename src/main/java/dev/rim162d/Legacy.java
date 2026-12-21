package dev.rim162d;

import java.util.Properties;
import net.minecraftforge.registries.*;
import net.minecraft.core.registries.Registries;

// Registry aliases only. Never read or modify the previous mod's server config.
final class Legacy {
    static void mappings(MissingMappingsEvent event) {
        var aliases=new Properties();
        try(var in=Legacy.class.getResourceAsStream("/legacy.properties")){
            if(in==null)return;
            aliases.load(in);
        }catch(java.io.IOException ignored){return;}
        String namespace=aliases.getProperty("namespace");
        String block=aliases.getProperty("station");
        for(var m:event.getMappings(Registries.BLOCK,namespace))if(m.getKey().getPath().equals(block))m.remap(RIM162D.STATION.get());
        for(var m:event.getMappings(Registries.ITEM,namespace))if(m.getKey().getPath().equals(block))m.remap(RIM162D.KIT.get());
        for(var m:event.getMappings(Registries.BLOCK_ENTITY_TYPE,namespace))if(m.getKey().getPath().equals(block))m.remap(RIM162D.TILE.get());
        for(var m:event.getMappings(Registries.ENTITY_TYPE,namespace))if(m.getKey().getPath().equals(aliases.getProperty("missile")))m.remap(RIM162D.MISSILE.get());
    }
}
