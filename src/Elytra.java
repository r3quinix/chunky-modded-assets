package moddedassets;

import se.llbit.chunky.entity.Poseable;
import se.llbit.chunky.resources.*;
import se.llbit.chunky.resources.texturepack.*;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import java.io.IOException;
import java.util.*;

/** Static, folded vanilla wings. Uses the original texture from Chunky's loaded
 * resource packs or the asset directory. No player cape fetching or animation. */
final class Elytra {
    static final String ID="minecraft:elytra";
    static final String MODERN="minecraft:entity/equipment/wings/elytra";
    static final String LEGACY="minecraft:entity/elytra";
    private final GeoArmor geo;
    private Texture texture;
    Elytra(GeoArmor geo){this.geo=geo;}
    synchronized Texture texture() throws Exception {
        if(texture!=null)return texture;
        for(String id:List.of(MODERN,LEGACY)){
            if(geo.assets.resources.containsKey(Assets.resource(id,"textures",".png"))){
                Texture t=geo.texture(id);validate(t);return texture=t;
            }
        }
        Texture t=new Texture();
        var alternatives=new AlternateTextures(
            new SimpleTexture("assets/minecraft/textures/entity/equipment/wings/elytra",t),
            new SimpleTexture("assets/minecraft/textures/entity/elytra",t));
        if(!ResourcePackLoader.loadResources(ResourcePackTextureLoader.singletonLoader("modded-assets:elytra",alternatives)))
            throw new IOException("Elytra texture missing; load the vanilla Minecraft resource pack or add its client JAR to modded-assets");
        validate(t);return texture=t;
    }
    static void validate(Texture t)throws IOException {
        int w=t.getWidth(),h=t.getHeight();
        if(w<64||h<32||w!=2*h)throw new IOException("Expected a 64x32 (or scaled) elytra texture");
    }
    static Vector4 uv(double u,double v,double w,double h,boolean mirror){
        return new Vector4((mirror?u+w:u)/64,(mirror?u:u+w)/64,1-(v+h)/32,1-v/32);
    }
    static List<Primitive> geometry(Texture texture,Poseable actor,boolean stand,Vector3 offset)throws IOException {
        validate(texture);
        List<Primitive> out=new ArrayList<>();
        // Wing texture uses a 10x20x2 box net at (22,0). Approximate resting pose,
        // with the wings attached behind the torso and spread symmetrically.
        Vector3 pos=new Vector3(actor.getPosition());pos.add(offset);
        Vector3 all=actor.getPose("all"),chest=actor.getPose("chest");
        Transform world=Transform.NONE.scale(actor.getScale()*(stand?1:.9375)).rotateX(all.x).rotateY(all.y).rotateZ(all.z).translate(pos);
        Transform torso=Transform.NONE.translate(0,-1.4375,0).rotateX(chest.x).rotateY(chest.y).rotateZ(chest.z).translate(0,1.4375,0).chain(world);
        for(int side:new int[]{-1,1}){
            // In Chunky's coordinates forward is -Z. Resting wings lean backward
            // below the shoulder anchor. The mirrored UV net reuses one texture.
            double pivot=side*5./16;
            double lo=side<0?0:-10./16,hi=side<0?10./16:0;
            Box b=new Box(lo,hi,-20./16,0,0,2./16);
            Transform t=Transform.NONE.rotateX(-Math.PI/12).rotateZ(side*Math.PI/12).translate(pivot,1.5,3./16).chain(torso);
            b.transform(t);boolean mirror=side>0;
            double u=22,v=0,w=10,h=20,d=2;
            b.addFrontFaces(out,texture,uv(u+d,v+d,w,h,mirror));
            b.addBackFaces(out,texture,uv(u+2*d+w,v+d,w,h,mirror));
            b.addLeftFaces(out,texture,uv(u+(mirror?0:d+w),v+d,d,h,mirror));
            b.addRightFaces(out,texture,uv(u+(mirror?d+w:0),v+d,d,h,mirror));
            b.addTopFaces(out,texture,uv(u+d,v,w,d,mirror));
            b.addBottomFaces(out,texture,uv(u+d+w,v,w,d,mirror));
        }
        return out;
    }
}
