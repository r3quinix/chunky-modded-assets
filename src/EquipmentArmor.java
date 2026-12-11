package moddedassets;

import se.llbit.chunky.entity.*;
import se.llbit.chunky.resources.Texture;
import se.llbit.chunky.renderer.scene.PlayerModel;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import java.io.*;
import java.util.*;
import java.util.zip.ZipFile;

/** Modern humanoid equipment and static Java model adapters. Asset-only. */
final class EquipmentArmor {
    record Custom(String model,String slot,double deformation){}
    static final Map<String,Custom> ALEX=Map.ofEntries(
        Map.entry("fedora",new Custom("ModelFedora","head",.5)),Map.entry("frontier_cap",new Custom("ModelFrontierCap","head",.5)),
        Map.entry("moose_headgear",new Custom("ModelMooseHeadgear","head",.5)),Map.entry("sombrero",new Custom("ModelSombrero","head",.5)),
        Map.entry("spiked_turtle_shell",new Custom("ModelSpikedTurtleShell","head",.5)),Map.entry("froststalker_helmet",new Custom("ModelFroststalkerHelmet","head",.5)),
        Map.entry("novelty_hat",new Custom("ModelNoveltyHat","head",.5)),Map.entry("roadrunner_boots",new Custom("ModelRoadrunnerBoots","feet",.5)),
        Map.entry("flying_fish_boots",new Custom("ModelFlyingFishBoots","feet",.5)),Map.entry("rocky_chestplate",new Custom("ModelRockyChestplate","chest",.7)),
        Map.entry("unsettling_kimono",new Custom("ModelUnsettlingKimono","chest",.5)),Map.entry("tarantula_hawk_elytra",new Custom("ModelAMElytra","chest",1)));
    record Choice(String texture,Custom custom,boolean wings){}
    final Assets assets;final GeoArmor geo;
    final Map<String,StaticLayer.Layer> cache=new HashMap<>();
    EquipmentArmor(Assets a,GeoArmor g){assets=a;geo=g;}
    Choice choose(String id,String slot){
        if(id.equals("minecraft:elytra")&&slot.equals("chest"))return new Choice("minecraft:entity/elytra",null,true);
        if(!id.contains(":")||id.startsWith("minecraft:"))return null;
        String ns=id.substring(0,id.indexOf(':')),name=id.substring(id.indexOf(':')+1);
        Custom c=ns.equals("alexsmobs")?ALEX.get(name):null;
        if(c!=null)return c.slot.equals(slot)&&assets.resources.containsKey(Assets.resource(ns+":armor/"+name,"textures",".png"))?new Choice(ns+":armor/"+name,c,name.equals("tarantula_hawk_elytra")):null;
        if(ns.equals("alexsmobs")&&((name.endsWith("_leggings")&&!slot.equals("legs"))||(name.equals("crocodile_chestplate")&&!slot.equals("chest"))))return null;
        String suffix=switch(slot){case "head"->"_helmet";case "chest"->"_chestplate";case "legs"->"_leggings";default->"_boots";};
        String base=name.endsWith(suffix)?name.substring(0,name.length()-suffix.length()):name;
        String layer=slot.equals("legs")?"humanoid_leggings":"humanoid";
        List<String> matches=new ArrayList<>();
        for(String key:assets.resources.keySet())if(key.startsWith("assets/"+ns+"/equipment/")&&key.endsWith(".json"))try{
            var list=assets.readJson(key).get("layers").object().get(layer).array();if(list.size()!=1)continue;
            var def=list.get(0).object();if(!def.get("dyeable").isUnknown())continue;
            String tex=Assets.id(def.get("texture").stringValue(""));String shortName=tex.substring(tex.indexOf(':')+1);
            boolean direct=key.equals(Assets.resource(ns+":"+name,"equipment",".json"))||key.equals(Assets.resource(ns+":"+base,"equipment",".json"));
            if(!direct&&!shortName.equals(name)&&!(name.endsWith(suffix)&&shortName.equals(base)))continue;
            String full=tex.substring(0,tex.indexOf(':')+1)+"entity/equipment/"+layer+"/"+shortName;
            if(assets.resources.containsKey(Assets.resource(full,"textures",".png")))matches.add(full);
        }catch(Exception ignored){}
        return matches.stream().distinct().count()==1?new Choice(matches.get(0),null,false):null;
    }
    synchronized StaticLayer.Layer customLayer(Choice c)throws Exception{
        var existing=cache.get(c.texture);if(existing!=null)return existing;
        var entry=assets.resources.get(Assets.resource(c.texture,"textures",".png"));
        String path="com/github/alexthe666/alexsmobs/client/model/layered/"+c.custom.model+".class";
        try(var z=new ZipFile(entry.archive().toFile())){var e=z.getEntry(path);if(e==null||e.getSize()<0||e.getSize()>Assets.LIMIT)throw new IOException("Missing or oversized model class");try(var in=z.getInputStream(e)){
            byte[] bytes=in.readNBytes(Assets.LIMIT+1);if(bytes.length>Assets.LIMIT)throw new IOException("Oversized model");
            var l=new StaticLayer(bytes,c.wings?"createLayer":"createArmorLayer").decode(c.custom.deformation);cache.put(c.texture,l);return l;
        }}
    }
    static String limb(String part){return switch(part){case "hat","head"->"head";case "body"->"chest";case "left_arm"->"leftArm";case "right_arm"->"rightArm";case "left_leg"->"leftLeg";case "right_leg"->"rightLeg";default->"";};}
    static boolean visible(String root,String slot){return switch(slot){case "head"->root.equals("head")||root.equals("hat");case "chest"->root.equals("body")||root.endsWith("_arm");case "legs"->root.equals("body")||root.endsWith("_leg");default->root.endsWith("_leg");};}
    static Transform local(double[] p){return Transform.NONE.rotateX(-p[3]).rotateY(-p[4]).rotateZ(p[5]).translate(-p[0]/16,-p[1]/16,p[2]/16);}
    static Transform limbPose(Poseable actor,boolean stand,String limb,Transform world){
        double armX=actor instanceof PlayerEntity p&&p.model==PlayerModel.ALEX?5.5/16:6./16;
        Vector3 pivot=switch(limb){case "head"->new Vector3(0,1.5,0);case "chest"->new Vector3(0,1.4375,0);case "leftArm"->new Vector3(-armX,1.4375,0);case "rightArm"->new Vector3(armX,1.4375,0);case "leftLeg"->new Vector3(-.125,.75,0);default->new Vector3(.125,.75,0);};
        Vector3 pose=new Vector3(actor.getPose(limb));if(stand&&!limb.equals("chest")){pose.x=-pose.x;pose.y=-pose.y;}
        Transform t=Transform.NONE;if(limb.equals("head"))t=t.scale(actor.getHeadScale());
        return t.rotateX(pose.x).rotateY(pose.y).rotateZ(pose.z).translate(pivot).chain(world);
    }
    static Vector4 uv(double u,double v,double w,double h,int tw,int th,boolean mirror){return new Vector4((mirror?u+w:u)/tw,(mirror?u:u+w)/tw,1-(v+h)/th,1-v/th);}
    static void emit(List<Primitive> out,StaticLayer.Cube c,Texture tex,int tw,int th,Transform t)throws IOException{
        double[] a=c.box();double w=a[3],h=a[4],d=a[5],f=c.inflate(),u=c.u(),v=c.v();boolean m=c.mirror();
        if(!Double.isFinite(f)||Math.abs(f)>8||w<0||h<0||d<0||u<0||v<0||u+2*w+2*d>tw+.001||v+d+h>th+.001)throw new IOException("Invalid cube dimensions or UV");
        // Some Java models use zero-thickness fins. Give these an imperceptible thickness so the BVH has valid faces.
        double ex=w==0?Math.max(f,.001):f,ey=h==0?Math.max(f,.001):f,ez=d==0?Math.max(f,.001):f;
        if(w+2*ex<=0||h+2*ey<=0||d+2*ez<=0)return;
        var b=new Box(-(a[0]+w+ex)/16,-(a[0]-ex)/16,-(a[1]+h+ey)/16,-(a[1]-ey)/16,(a[2]-ez)/16,(a[2]+d+ez)/16);b.transform(t);
        if(w>0&&h>0){b.addFrontFaces(out,tex,uv(u+d,v+d,w,h,tw,th,m));b.addBackFaces(out,tex,uv(u+2*d+w,v+d,w,h,tw,th,m));}
        if(d>0&&h>0){b.addLeftFaces(out,tex,uv(u+(m?0:d+w),v+d,d,h,tw,th,m));b.addRightFaces(out,tex,uv(u+(m?d+w:0),v+d,d,h,tw,th,m));}
        if(w>0&&d>0){b.addTopFaces(out,tex,uv(u+d,v,w,d,tw,th,m));b.addBottomFaces(out,tex,uv(u+d+w,v,w,d,tw,th,m));}
    }
    static void part(List<Primitive> out,StaticLayer.Part p,Texture tex,int tw,int th,Transform t,boolean own,int depth)throws IOException{
        if(depth>32||out.size()>50000)throw new IOException("Model complexity limit");if(own)for(var c:p.cubes)emit(out,c,tex,tw,th,t);for(var child:p.children.values())part(out,child,tex,tw,th,local(child.pose).chain(t),true,depth+1);
    }
    List<Primitive> armour(Choice c,String slot,Poseable actor,boolean stand,Vector3 offset)throws Exception{
        Texture tex;StaticLayer.Layer layer;
        if(c.wings&&c.custom==null)return Elytra.geometry(geo.elytra.texture(),actor,stand,offset);
        tex=geo.texture(c.texture);layer=c.custom!=null?customLayer(c):new StaticLayer.Layer(StaticLayer.humanoid(slot.equals("legs")?.5:1),64,32);
        Vector3 all=actor.getPose("all"),pos=new Vector3(actor.getPosition());pos.add(offset);Transform world=Transform.NONE.scale(actor.getScale()*(stand?1:.9375)).rotateX(all.x).rotateY(all.y).rotateZ(all.z).translate(pos);
        List<Primitive> out=new ArrayList<>();for(var p:layer.root().children.values())if(visible(p.name,slot)&&(!c.wings||p.name.equals("body"))){
            String limb=limb(p.name);if(limb.isEmpty())continue;Transform t=limbPose(actor,stand,limb,world);
            // The humanoid body pivot is one pixel below the head pivot in Chunky.
            if(p.name.equals("body"))t=Transform.NONE.translate(0,1./16,0).chain(t);
            // Vanilla arm local boxes are offset asymmetrically from their pivots, as in Minecraft.
            part(out,p,tex,layer.w(),layer.h(),t,!c.wings,0);
        }if(out.isEmpty())throw new IOException("No supported equipment geometry");return out;
    }
}
