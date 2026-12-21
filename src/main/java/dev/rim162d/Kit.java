package dev.rim162d;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import java.util.function.Consumer;

final class Kit extends BlockItem {
    Kit(Block block){super(block,new Properties());}
    @Override public void initializeClient(Consumer<IClientItemExtensions> c){
        c.accept(new IClientItemExtensions(){
            private Client.InventoryModel renderer;
            public BlockEntityWithoutLevelRenderer getCustomRenderer(){
                if(renderer==null)renderer=new Client.InventoryModel();
                return renderer;
            }
        });
    }
}
