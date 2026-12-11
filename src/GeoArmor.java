package moddedassets;

import se.llbit.chunky.entity.*;
import se.llbit.chunky.resources.*;
import se.llbit.chunky.world.material.TextureMaterial;
import se.llbit.json.*;
import se.llbit.math.*;
import se.llbit.math.bvh.BVH;
import se.llbit.math.primitive.*;
import se.llbit.util.TaskTracker;
import se.llbit.log.Log;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Static Bedrock/Geo armour, using Chunky's native triangle and BVH interfaces.
 * No mod classes are loaded. Only armour bindings (not geometry) are mod-specific. */
final class GeoArmor {
    static final String BUILDER="MODDED_ASSETS";
    static final String[] SLOTS={"head","chest","legs","feet"};
    record Binding(String model,String texture){}
    record Bone(String name,String parent,double[] pivot,double[] rotation,boolean mirror,JsonArray cubes){}
    record Mesh(int width,int height,Map<String,Bone> bones){}
    record Part(String slot,String limb, Bone root,List<Bone> chain,JsonObject cube){}
    final Assets assets;
    final EquipmentArmor equipment;
    final Elytra elytra;
    final Map<String,Binding> overrides=new HashMap<>();
    final Map<String,Mesh> models=new HashMap<>();
    final Map<String,Texture> textures=new HashMap<>();
    final Set<String> warnings=new HashSet<>();
    GeoArmor(Assets assets,Path directory) {
        this.assets=assets;this.equipment=new EquipmentArmor(assets,this);this.elytra=new Elytra(this);
        for(String set:List.of("paladin_armor","crusader_armor","netherite_crusader_armor","priest_robe","prior_robe","netherite_prior_robe"))
            overrides.put("paladins:"+set,new Binding("paladins:"+(set.endsWith("robe")?"priest_robes":"paladin_armor"),"paladins:armor/"+set));
        // RPG Series Rogues: shared meshes, per-set textures (upstream renderer bindings).
        for(String set:List.of("warrior_armor","berserker_armor","netherite_berserker_armor"))
            overrides.put("rogues:"+set,new Binding("rogues:warrior_armor","rogues:armor/"+set));
        for(String set:List.of("rogue_armor","assassin_armor","netherite_assassin_armor"))
            overrides.put("rogues:"+set,new Binding("rogues:rogue_armor","rogues:armor/"+set));
        Path mapping=directory.resolve("armor-mappings.json");
        if(Files.isRegularFile(mapping))try {
            if(Files.size(mapping)>Assets.LIMIT)throw new IOException("Mapping file too large");
            for(var entry:Assets.parse(Files.readAllBytes(mapping))) {
                var j=entry.value.object();String m=j.get("model").stringValue(""),t=j.get("texture").stringValue("");
                if(!m.isEmpty()&&!t.isEmpty())overrides.put(entry.name,new Binding(m,t));
            }
        }catch(Exception e){Log.warn("Modded Assets: invalid armor-mappings.json",e);}
    }
    private static String suffix(String slot){return switch(slot){case "head"->"helmet";case "chest"->"chestplate";case "legs"->"leggings";default->"boots";};}
    Binding binding(String item,String slot){
        if(!item.contains(":")||item.startsWith("minecraft:"))return null;
        Binding exact=overrides.get(item);if(exact!=null)return exact;
        for(String s:List.of("_"+slot,"_"+suffix(slot)))if(item.endsWith(s)){
            String base=item.substring(0,item.length()-s.length());Binding mapped=overrides.get(base);if(mapped!=null)return mapped;
            String ns=base.substring(0,base.indexOf(':')),name=base.substring(base.indexOf(':')+1);
            var guessed=new Binding(base,ns+":armor/"+name);
            if(assets.resources.containsKey(Assets.resource(guessed.model,"geo",".geo.json"))&&assets.resources.containsKey(Assets.resource(guessed.texture,"textures",".png")))return guessed;
        }
        return null;
    }
    static double[] optionalVec(JsonObject j,String key,double[] def)throws IOException{return j.get(key).isUnknown()?def:Assets.vec(j.get(key),3);}
    synchronized Mesh mesh(String id)throws Exception{
        if(models.containsKey(id))return models.get(id);
        var geometries=assets.readJson(Assets.resource(id,"geo",".geo.json")).get("minecraft:geometry").array();
        if(geometries.size()!=1)throw new IOException("Expected one static geometry");
        var geo=geometries.get(0).object();var desc=geo.get("description").object();int w=desc.get("texture_width").intValue(0),h=desc.get("texture_height").intValue(0);
        if(w<1||h<1||w>2048||h>2048)throw new IOException("Invalid armour UV dimensions");
        Map<String,Bone> bones=new LinkedHashMap<>();int count=0;
        for(var value:geo.get("bones").array()){
            var j=value.object();String name=j.get("name").stringValue("");var cubes=j.get("cubes").array();count+=cubes.size();
            if(name.isEmpty()||bones.size()>=256||count>2048||bones.containsKey(name))throw new IOException("Invalid or oversized bone hierarchy");
            bones.put(name,new Bone(name,j.get("parent").stringValue(""),optionalVec(j,"pivot",new double[3]),optionalVec(j,"rotation",new double[3]),j.get("mirror").boolValue(false),cubes));
        }
        for(Bone b:bones.values())chain(b,bones);
        Mesh result=new Mesh(w,h,Collections.unmodifiableMap(bones));models.put(id,result);return result;
    }
    static List<Bone> chain(Bone b,Map<String,Bone> bones)throws IOException{
        List<Bone> chain=new ArrayList<>();Set<String> seen=new HashSet<>();
        while(b!=null){if(!seen.add(b.name)||chain.size()>=32)throw new IOException("Bone cycle/depth limit");chain.add(b);if(b.parent.isEmpty())break;b=bones.get(b.parent);if(b==null)throw new IOException("Missing parent bone");}return chain;
    }
    synchronized Texture texture(String id)throws Exception{
        if(textures.containsKey(id))return textures.get(id);
        byte[] bytes=assets.read(Assets.resource(id,"textures",".png"));
        try(var in=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(in);if(!readers.hasNext())throw new IOException("Invalid armour PNG");var reader=readers.next();
            try {reader.setInput(in);int w=reader.getWidth(0),h=reader.getHeight(0);if(w<1||h<1||w>2048||h>2048)throw new IOException("Armour texture too large");
                var image=reader.read(0);var bitmap=new BitmapImage(w,h);image.getRGB(0,0,w,h,bitmap.data,0,w);
                for(int i=0;i<bitmap.data.length;i++)if((bitmap.data[i]>>>24)!=0)bitmap.data[i]|=0xff000000;
                var t=new Texture(bitmap);textures.put(id,t);return t;
            }finally{reader.dispose();}
        }
    }
    static List<Part> parts(Mesh mesh)throws IOException{
        List<Part> result=new ArrayList<>();
        for(Bone b:mesh.bones.values()){
            if(b.cubes.isEmpty())continue;
            var chain=chain(b,mesh.bones);String limb=null,slot=null;Bone root=null;
            for(Bone ancestor:chain){
                switch(ancestor.name){
                    case "armorHead" -> {slot="head";limb="head";}
                    case "armorBody" -> {slot="chest";limb="chest";}
                    case "armorLeftArm" -> {slot="chest";limb="leftArm";}
                    case "armorRightArm" -> {slot="chest";limb="rightArm";}
                    case "armorLeftLeg" -> {slot="legs";limb="leftLeg";}
                    case "armorRightLeg" -> {slot="legs";limb="rightLeg";}
                    case "armorLeftBoot" -> {slot="feet";limb="leftLeg";}
                    case "armorRightBoot" -> {slot="feet";limb="rightLeg";}
                }
                if(ancestor.name.startsWith("biped"))root=ancestor;
                if(slot!=null&&root!=null)break;
            }
            if(slot==null||root==null)throw new IOException("Unrecognised armour bone "+b.name);
            for(var cube:b.cubes)result.add(new Part(slot,limb,root,chain,cube.object()));
        }
        return result;
    }
    // Geo coordinates: +Y up, +X wearer left. Chunky has wearer-left on -X.
    static Vector3 point(double[] p){return new Vector3(-p[0]/16,p[1]/16,p[2]/16);}
    static Transform around(Transform t,double[] pivot,double[] rotation){
        Vector3 p=point(pivot);double r=Math.PI/180;
        return t.translate(-p.x,-p.y,-p.z).rotateX(rotation[0]*r).rotateY(-rotation[1]*r).rotateZ(-rotation[2]*r).translate(p);
    }
    static Vector4 uv(double u,double v,double w,double h,Mesh m,boolean mirror){
        double a=u/m.width,b=(u+w)/m.width;
        return new Vector4(mirror?b:a,mirror?a:b,1-(v+h)/m.height,1-v/m.height);
    }
    static void cube(Collection<Primitive> out,Part part,Mesh mesh,Texture tex,Poseable actor,boolean stand,Transform world)throws Exception{
        var j=part.cube;double[] a=Assets.vec(j.get("origin"),3),s=Assets.vec(j.get("size"),3),p=optionalVec(j,"pivot",a),rot=optionalVec(j,"rotation",new double[3]);
        double inflate=j.get("inflate").doubleValue(0);if(!Double.isFinite(inflate)||Math.abs(inflate)>8)throw new IOException("Invalid inflate");
        for(double n:s)if(n<=0)throw new IOException("Unsupported zero-sized cube");
        if(s[0]+2*inflate<=0||s[1]+2*inflate<=0||s[2]+2*inflate<=0)throw new IOException("Collapsed cube");
        var uvs=j.get("uv");if(!uvs.isArray()||uvs.array().size()!=2)throw new IOException("Only box UV supported");
        double u=uvs.array().get(0).doubleValue(Double.NaN),v=uvs.array().get(1).doubleValue(Double.NaN);
        double w=s[0],h=s[1],d=s[2];if(!Double.isFinite(u)||!Double.isFinite(v)||u<0||v<0||u+2*w+2*d>mesh.width+.01||v+d+h>mesh.height+.01)throw new IOException("UV outside texture");
        boolean mirror=j.get("mirror").boolValue(part.chain.get(0).mirror);
        var box=new Box(-(a[0]+w+inflate)/16,-(a[0]-inflate)/16,(a[1]-inflate)/16,(a[1]+h+inflate)/16,(a[2]-inflate)/16,(a[2]+d+inflate)/16);
        Transform t=around(Transform.NONE,p,rot);
        for(Bone b:part.chain)t=around(t,b.pivot,b.rotation);
        // Match snapshot 495's vanilla armour pivots for the live entity pose.
        // Static geometry and bone rotations above still use the source JSON pivots.
        double armX=(actor instanceof PlayerEntity player && player.model==se.llbit.chunky.renderer.scene.PlayerModel.ALEX)?5.5/16:6./16;
        Vector3 pivot=switch(part.limb){
            case "head"->new Vector3(0,1.5,0);
            case "chest"->new Vector3(0,1.4375,0);
            case "leftArm"->new Vector3(-armX,1.4375,0);
            case "rightArm"->new Vector3(armX,1.4375,0);
            case "leftLeg"->new Vector3(-.125,.75,0);
            case "rightLeg"->new Vector3(.125,.75,0);
            default->point(part.root.pivot);
        };
        Vector3 pose=actor.getPose(part.limb);
        if(stand&&!part.limb.equals("chest")){pose.x=-pose.x;pose.y=-pose.y;}
        t=t.translate(-pivot.x,-pivot.y,-pivot.z);
        if(part.limb.equals("head"))t=t.scale(actor.getHeadScale());
        t=t.rotateX(pose.x).rotateY(pose.y).rotateZ(pose.z).translate(pivot).chain(world);
        box.transform(t);
        // Standard box-UV net; mirror swaps side faces and reverses U.
        box.addFrontFaces(out,tex,uv(u+d,v+d,w,h,mesh,mirror));
        box.addBackFaces(out,tex,uv(u+2*d+w,v+d,w,h,mesh,mirror));
        box.addLeftFaces(out,tex,uv(u+(mirror?0:d+w),v+d,d,h,mesh,mirror));
        box.addRightFaces(out,tex,uv(u+(mirror?d+w:0),v+d,d,h,mesh,mirror));
        box.addTopFaces(out,tex,uv(u+d,v,w,d,mesh,mirror));
        box.addBottomFaces(out,tex,uv(u+d+w,v,w,d,mesh,mirror));
    }
    List<Primitive> armour(Binding binding,String slot,Poseable actor,boolean stand,Vector3 offset)throws Exception{
        Mesh mesh=mesh(binding.model);Texture tex=texture(binding.texture);List<Primitive> result=new ArrayList<>();
        Vector3 all=actor.getPose("all"),pos=new Vector3(actor.getPosition());pos.add(offset);
        Transform world=Transform.NONE.scale(actor.getScale()*(stand?1:.9375)).rotateX(all.x).rotateY(all.y).rotateZ(all.z).translate(pos);
        for(Part part:parts(mesh))if(slot.equals(part.slot))cube(result,part,mesh,tex,actor,stand,world);
        if(result.isEmpty())throw new IOException("No geometry for slot "+slot);return result;
    }
    void warn(String id,Exception e){synchronized(warnings){if(warnings.add(id))Log.warn("Modded Assets armour: "+id+": "+e.getMessage());}}
    Entity wrap(Entity actor){
        if(!(actor instanceof PlayerEntity)&&!(actor instanceof ArmorStand))return actor;
        Geared geared=(Geared)actor;Poseable pose=(Poseable)actor;
        Map<String,Binding> selected=new LinkedHashMap<>();
        Map<String,EquipmentArmor.Choice> standard=new LinkedHashMap<>();
        for(String slot:SLOTS){String id=geared.getGear().get(slot).object().get("id").stringValue("");Binding b=binding(id,slot);if(b!=null)selected.put(slot,b);else {var c=equipment.choose(id,slot);if(c!=null)standard.put(slot,c);}}
        if(selected.isEmpty()&&standard.isEmpty())return actor;
        return new Entity(new Vector3(actor.position)){
            @Override public Collection<Primitive> primitives(Vector3 offset){
                List<Primitive> imported=new ArrayList<>();JsonObject gear=geared.getGear().copy();
                for(var entry:selected.entrySet())try{
                    imported.addAll(armour(entry.getValue(),entry.getKey(),pose,actor instanceof ArmorStand,offset));gear.remove(entry.getKey());
                }catch(Exception e){warn(geared.getGear().get(entry.getKey()).object().get("id").stringValue(""),e);}
                for(var entry:standard.entrySet())try{
                    imported.addAll(equipment.armour(entry.getValue(),entry.getKey(),pose,actor instanceof ArmorStand,offset));gear.remove(entry.getKey());
                }catch(Exception e){warn(geared.getGear().get(entry.getKey()).object().get("id").stringValue(""),e);}
                if(imported.isEmpty())return actor.primitives(offset);
                // Copy only for primitive generation; no mutation of original actors or scene JSON.
                JsonObject snapshot=actor.toJson().object().copy();snapshot.remove("gear");snapshot.add("gear",gear);
                Entity copy=actor instanceof PlayerEntity?new PlayerEntity(snapshot):new ArmorStand(snapshot);
                imported.addAll(copy.primitives(offset));return imported;
            }
            @Override public JsonValue toJson(){return actor.toJson();}
        };
    }
    void register(){
        var delegate=BVH.Factory.DEFAULT_IMPLEMENTATION;
        BVH.Factory.addBVHBuilder(new BVH.Factory.BVHBuilder(){
            public String getName(){return BUILDER;}
            public String getDescription(){return "Modded Assets armour (native SAH_MA BVH)";}
            public BVH create(Collection<Entity> entities,Vector3 offset,TaskTracker.Task task){
                List<Entity> wrapped=new ArrayList<>(entities.size());for(Entity e:entities)wrapped.add(wrap(e));return delegate.create(wrapped,offset,task);
            }
        });
    }
}
