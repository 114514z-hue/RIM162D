package dev.rim162d;

import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class Panel extends AbstractContainerMenu {
    final Launcher w;
    final ContainerData values;
    Panel(int id,Inventory inv){this(id,inv,null);}
    Panel(int id,Inventory inv,Launcher tile){
        super(RIM162D.PANEL.get(),id);w=tile;
        values=tile==null?new SimpleContainerData(8):new ContainerData(){
            public int get(int i){return switch(i){
                case 0->w.ammo;case 1->w.reload;case 2->w.status();case 3->w.enabled?1:0;
                case 4->w.mode;case 5->Settings.range.get();case 6->w.canEdit(inv.player)?1:0;
                default->w.delay;
            };}
            public void set(int i,int x){}
            public int getCount(){return 8;}
        };
        addDataSlots(values);
    }
    int get(int i){return values.get(i);}
    public boolean stillValid(Player p){
        return w==null||!w.isRemoved() && w.getLevel()==p.level() && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(w.getBlockPos()))<=64;
    }
    public boolean clickMenuButton(Player p,int button){
        if(w==null||!stillValid(p)||!w.canEdit(p))return false;
        if(button==0)w.enabled=!w.enabled;
        else if(button==1)w.mode^=1;
        else return false;
        w.sync();return true;
    }
    public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
}

