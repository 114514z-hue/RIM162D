package dev.rim162d;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.ForgeRegistries;

final class Rules {
    static final TagKey<EntityType<?>> SAFE=TagKey.create(Registries.ENTITY_TYPE,RIM162D.id("protected"));
    // No dependency on another mod's class loader or optional API.
    static final ClassValue<Boolean> VEHICLE=new ClassValue<>(){
        protected Boolean computeValue(Class<?> c){
            for(;c!=null;c=c.getSuperclass()){
                String name=c.getName().toLowerCase(Locale.ROOT);
                if(name.contains(".vehicle.") || name.contains(".vehicles.") || name.endsWith("vehicleentity"))return true;
            }
            return false;
        }
    };
    static boolean eligible(ServerLevel level,LivingEntity e,UUID owner,String name,int mode){
        if(e instanceof Player || e instanceof net.minecraft.world.entity.decoration.ArmorStand || !e.isAlive() || e.isInvulnerable() || e.isSpectator()
                || e.isVehicle() || e.isPassenger() || e.getType().is(SAFE) || VEHICLE.get(e.getClass()))return false;
        if(e instanceof OwnableEntity pet && pet.getOwnerUUID()!=null || e instanceof TamableAnimal a && a.isTame()) return false;
        if(owner!=null){
            Entity who=level.getServer().getPlayerList().getPlayer(owner);
            if(owner.equals(e.getUUID()) || (who!=null && (who.isAlliedTo(e)||e.isAlliedTo(who))))return false;
            var team=level.getScoreboard().getPlayersTeam(name);
            if(team!=null && team.isAlliedTo(e.getTeam()))return false;
        }
        var id=ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if(id==null || (id.getNamespace().equals("minecraft") && !(e instanceof Mob)))return false;
        if(matches(Settings.deny.get(),id))return false;
        if(matches(Settings.allow.get(),id))return true;
        if(e.getType()==EntityType.ENDERMAN)return Settings.ender.get();
        if(!id.getNamespace().equals("minecraft"))return mode==0 && Settings.foreign.get();
        return Settings.enemies.get() && (e instanceof Enemy || e.getType().getCategory()==MobCategory.MONSTER);
    }
    static boolean matches(List<? extends String> entries,net.minecraft.resources.ResourceLocation id){
        return !entries.isEmpty() && (entries.contains(id.toString())||entries.contains(id.getNamespace()+":*"));
    }
    static boolean exposed(ServerLevel l,LivingEntity e){
        var p=e.blockPosition();
        return l.hasChunkAt(p) && (!Settings.sky.get() ||
            l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ())<=e.getBoundingBox().maxY+.2);
    }
    // A roof above the station is normal in a cavern. Check the entire arc before committing.
    static boolean covered(ServerLevel l, BlockPos p){
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ())>p.getY()+2;
    }
    static boolean reachable(ServerLevel l,BlockPos p,boolean indoors,LivingEntity e){
        if(!l.hasChunkAt(e.blockPosition()))return false;
        if(indoors || exposed(l,e))return true;
        // At the edge of an awning permit visible targets at ground level only.
        return e.getY()>=p.getY()-2 && clear(l,Vec3.atCenterOf(p.above(2)),e.getBoundingBox().getCenter(),e);
    }
    static boolean clear(ServerLevel l, Vec3 a, Vec3 b, Entity context){
        int x=(int)Math.floor(Math.min(a.x,b.x))-1,z=(int)Math.floor(Math.min(a.z,b.z))-1;
        int u=(int)Math.floor(Math.max(a.x,b.x))+1,v=(int)Math.floor(Math.max(a.z,b.z))+1;
        return l.hasChunksAt(x,z,u,v) && l.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,context)).getType()==HitResult.Type.MISS;
    }
    static float amount(double d){
        double r=Settings.radius.get(), c=Math.min(Settings.core.get(),r);
        return (float)(Settings.damage.get()*(d<=c?1:d>=r?0:(r-d)/(r-c)));
    }
}

