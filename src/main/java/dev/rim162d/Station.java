package dev.rim162d;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

final class Station extends BaseEntityBlock {
    static final EnumProperty<DoubleBlockHalf> HALF=BlockStateProperties.DOUBLE_BLOCK_HALF;
    Station(){
        super(Properties.of().strength(4,10).sound(SoundType.METAL).noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).requiresCorrectToolForDrops());
        registerDefaultState(stateDefinition.any().setValue(HALF,DoubleBlockHalf.LOWER));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HALF);}
    static boolean lower(BlockState s){return s.getValue(HALF)==DoubleBlockHalf.LOWER;}
    public BlockState getStateForPlacement(BlockPlaceContext c){
        BlockPos p=c.getClickedPos().above();
        return !c.getLevel().isOutsideBuildHeight(p) && c.getLevel().getBlockState(p).canBeReplaced(c)?defaultBlockState():null;
    }
    public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
        l.setBlock(p.above(),s.setValue(HALF,DoubleBlockHalf.UPPER),3);
        if(who!=null && l.getBlockEntity(p) instanceof Launcher w){w.yaw=w.oldYaw=180-who.getYRot(); w.owner=who.getUUID(); w.name=who.getScoreboardName(); w.setChanged();}
    }
    public BlockState updateShape(BlockState s,Direction side,BlockState n,LevelAccessor l,BlockPos p,BlockPos q){
        if(side==(lower(s)?Direction.UP:Direction.DOWN) && (!n.is(this)||lower(n)==lower(s))) return Blocks.AIR.defaultBlockState();
        return s;
    }
    public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(player instanceof ServerPlayer sp && l.getBlockEntity(lower(s)?p:p.below()) instanceof Launcher w) sp.openMenu(w);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    public RenderShape getRenderShape(BlockState s){ return RenderShape.ENTITYBLOCK_ANIMATED; }
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return lower(s)?new Launcher(p,s):null;}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return l.isClientSide || !lower(s)?null:createTickerHelper(t,RIM162D.TILE.get(),Launcher::run);
    }
}



