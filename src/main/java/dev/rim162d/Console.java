package dev.rim162d;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class Console extends AbstractContainerScreen<Panel> {
    static final int INK=0xff0d1722,EDGE=0xff43596d,FACE=0xff192937,TXT=0xffe3efec,MUTE=0xff99b2c3,MINT=0xff60f3d0,AMBER=0xffffb448;
    Button power,filter;
    Console(Panel p,Inventory i,Component title){super(p,i,title);imageWidth=224;imageHeight=168;}
    static Component tr(String k){return Component.translatable("ui.rim162d."+k);}
    Button control(int i){
        return addRenderableWidget(Button.builder(Component.empty(),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i))
                .bounds(leftPos+12+102*i,topPos+135,98,21).build());
    }
    protected void init(){super.init();power=control(0);filter=control(1);update();}
    void update(){
        power.active=filter.active=menu.get(6)>0;
        power.setMessage(tr("power").copy().append("  /  ").append(tr(menu.get(3)>0?"on":"off")));
        filter.setMessage(tr("filter").copy().append("  /  ").append(tr(menu.get(4)==0?"default":"vanilla")));
    }
    public void render(GuiGraphics g,int x,int y,float pt){update();renderBackground(g);super.render(g,x,y,pt);}
    void text(GuiGraphics g,Component s,int x,int y,int color){g.drawString(font,s,x,y,color,false);}
    protected void renderBg(GuiGraphics g,float pt,int x,int y){
        int l=leftPos,t=topPos;
        g.fill(l-1,t-1,l+225,t+169,EDGE);g.fill(l,t,l+224,t+168,INK);
        g.fill(l,t,l+224,t+27,FACE);g.fill(l,t,l+4,t+27,MINT);
        g.fill(l+12,t+37,l+94,t+95,FACE);g.fill(l+100,t+37,l+212,t+95,FACE);
        int a=menu.get(0),n=menu.get(1),delay=menu.get(7);
        for(int i=0;i<8;i++){
            int dx=l+20+8*i;
            boolean loaded=i>=8-a;
            g.fill(dx,t+62,dx+7,t+86,INK);
            int c=loaded?MINT:EDGE;
            g.fill(dx+2,t+68,dx+5,t+81,c);g.fill(dx+3,t+65,dx+4,t+68,c);
            g.fill(dx+1,t+78,dx+6,t+81,c);g.fill(dx+2,t+70,dx+5,t+71,INK);
        }
        g.fill(l+12,t+120,l+212,t+124,FACE);
        g.fill(l+12,t+120,l+12+(n>0?200*(160-n)/160:200-10*delay),t+124,n>0?AMBER:MINT);
    }
    protected void renderLabels(GuiGraphics g,int x,int y){
        int s=menu.get(2),n=menu.get(1);
        text(g,title,13,10,TXT);text(g,menu.get(6)==0?tr("locked"):Component.literal("MK 29"),171,10,MUTE);
        text(g,tr("ammo"),19,46,MUTE);text(g,Component.literal(menu.get(0)+"/8"),68,46,TXT);
        text(g,tr("radar"),108,46,MUTE);text(g,Component.literal(menu.get(5)+" m"),174,46,TXT);
        g.fill(108,69,113,74,(s==4||s==6)?MINT:AMBER);
        text(g,tr("state"+s),119,68,(s==4||s==6)?MINT:AMBER);
        text(g,tr(n==0&&menu.get(7)>0?"state3":"reload"),12,105,MUTE);
        text(g,Component.literal(n>0?(160-n)*100/160+"%   "+(n/20)+"."+(n%20/2)+" s":menu.get(7)>0?menu.get(7)+" t":"100%"),151,105,TXT);
    }
}

