package dev.rim162d;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

// Model two independent container data streams without starting public network listeners.
final class Mirror implements ContainerSynchronizer {
    final Panel client,server;
    Mirror(int id,Inventory inv,Launcher w){
        client=new Panel(id,inv);
        server=new Panel(id,inv,w);server.setSynchronizer(this);
    }
    public void sendInitialData(AbstractContainerMenu menu,NonNullList<ItemStack> items,ItemStack carried,int[] data){
        for(int i=0;i<data.length;i++)client.setData(i,data[i]);
    }
    public void sendSlotChange(AbstractContainerMenu m,int i,ItemStack s){}
    public void sendCarriedChange(AbstractContainerMenu m,ItemStack s){}
    public void sendDataChange(AbstractContainerMenu m,int i,int value){client.setData(i,value);}
    boolean matches(){
        server.broadcastChanges();
        for(int i=0;i<8;i++)if(client.get(i)!=server.get(i))return false;
        return true;
    }
}

