package moddedassets;

import se.llbit.chunky.entity.Entity;
import se.llbit.chunky.resources.Texture;
import se.llbit.json.*;
import se.llbit.log.Log;
import se.llbit.math.*;
import se.llbit.math.primitive.Primitive;
import se.llbit.nbt.Tag;
import java.io.*;
import java.util.*;
import java.util.zip.ZipFile;

/** Adult default-pose models, read from the local original asset archive. */
final class MobAssets {
    record Binding(String model,String texture,double scale,Set<String> hidden){}
    static final Map<String,Binding> BINDINGS=Map.ofEntries(
        Map.entry("alexsmobs:platypus",new Binding("ModelPlatypus","alexsmobs:entity/platypus",0.9,Set.of("fedora"))),
        Map.entry("alexsmobs:raccoon",new Binding("ModelRaccoon","alexsmobs:entity/raccoon",0.75,Set.of())),
        Map.entry("alexsmobs:grizzly_bear",new Binding("ModelGrizzlyBear","alexsmobs:entity/grizzly_bear",1,Set.of("hat","microphone"))),
        Map.entry("alexsmobs:moose",new Binding("ModelMoose","alexsmobs:entity/moose_antlered",1,Set.of())),
        Map.entry("alexsmobs:gazelle",new Binding("ModelGazelle","alexsmobs:entity/gazelle",0.8,Set.of())),
        Map.entry("alexsmobs:skunk",new Binding("ModelSkunk","alexsmobs:entity/skunk",1,Set.of())),
        Map.entry("alexsmobs:bison",new Binding("ModelBison","alexsmobs:entity/bison",1,Set.of())),
        Map.entry("alexsmobs:roadrunner",new Binding("ModelRoadrunner","alexsmobs:entity/roadrunner",1,Set.of())),
        Map.entry("alexsmobs:toucan",new Binding("ModelToucan","alexsmobs:entity/toucan/toucan_0",0.9,Set.of())),
        Map.entry("alexsmobs:blue_jay",new Binding("ModelBlueJay","alexsmobs:entity/blue_jay",0.9,Set.of())),
        Map.entry("alexsmobs:hummingbird",new Binding("ModelHummingbird","alexsmobs:entity/hummingbird_0",0.75,Set.of())),
        Map.entry("alexsmobs:crow",new Binding("ModelCrow","alexsmobs:entity/crow",1,Set.of())),
        Map.entry("alexsmobs:crocodile",new Binding("ModelCrocodile","alexsmobs:entity/crocodile_0",0.9,Set.of("crown"))),
        Map.entry("alexsmobs:alligator_snapping_turtle",new Binding("ModelAlligatorSnappingTurtle","alexsmobs:entity/alligator_snapping_turtle",1,Set.of())),
        Map.entry("alexsmobs:lobster",new Binding("ModelLobster","alexsmobs:entity/lobster_red",1,Set.of())),
        Map.entry("alexsmobs:seal",new Binding("ModelSeal","alexsmobs:entity/seal/seal_brown_0",1,Set.of())),
        Map.entry("alexsmobs:gorilla",new Binding("ModelGorilla","alexsmobs:entity/gorilla",1,Set.of())),
        Map.entry("alexsmobs:kangaroo",new Binding("ModelKangaroo","alexsmobs:entity/kangaroo",1,Set.of())),
        Map.entry("alexsmobs:tiger",new Binding("ModelTiger","alexsmobs:entity/tiger/tiger",1,Set.of())),
        Map.entry("alexsmobs:rhinoceros",new Binding("ModelRhinoceros","alexsmobs:entity/rhinoceros",1.1,Set.of())),
        Map.entry("alexsmobs:capuchin_monkey",new Binding("ModelCapuchinMonkey","alexsmobs:entity/capuchin_monkey_0",0.8,Set.of())),
        Map.entry("alexsmobs:sugar_glider",new Binding("ModelSugarGlider","alexsmobs:entity/sugar_glider",1,Set.of())),
        Map.entry("alexsmobs:jerboa",new Binding("ModelJerboa","alexsmobs:entity/jerboa",0.8,Set.of())));
    record Spec(String id,double x,double y,double z,double yaw,String key){
        boolean valid(){return BINDINGS.containsKey(id)&&Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)&&Double.isFinite(yaw)&&Math.abs(x)<3.1e7&&Math.abs(z)<3.1e7&&Math.abs(y)<4096&&Math.abs(yaw)<1e7&&key.length()<256;}
        JsonObject json(){var j=new JsonObject();j.add("id",id);j.add("x",x);j.add("y",y);j.add("z",z);j.add("yaw",yaw);j.add("key",key);return j;}
        static Spec read(JsonValue v){var j=v.object();return new Spec(j.get("id").stringValue(""),j.get("x").doubleValue(Double.NaN),j.get("y").doubleValue(Double.NaN),j.get("z").doubleValue(Double.NaN),j.get("yaw").doubleValue(Double.NaN),j.get("key").stringValue(""));}
    }
    // Native NamedTag.quickParse removes matched names from the input set.
    static Set<String> entityTagNames(){return new HashSet<>(Set.of(".Entities"));}
    static Spec fromNbt(Tag t,int cx,int cz,int ymin,int ymax){
        String id=t.get("id").stringValue("");if(!BINDINGS.containsKey(id)||t.get("Age").intValue(0)<0)return null;
        Tag p=t.get("Pos"),r=t.get("Rotation");if(!p.isList()||p.asList().size()!=3||!r.isList()||r.asList().size()<1)return null;
        double x=p.get(0).doubleValue(Double.NaN),y=p.get(1).doubleValue(Double.NaN),z=p.get(2).doubleValue(Double.NaN),yaw=r.get(0).floatValue(Float.NaN);
        int[] uuid=t.get("UUID").intArray(new int[0]);String key=uuid.length==4?Arrays.toString(uuid):id+":"+x+":"+y+":"+z;
        Spec s=new Spec(id,x,y,z,yaw,key);if(!s.valid()||Math.floor(x/16)!=cx||Math.floor(z/16)!=cz||y<ymin||y>=ymax)return null;return s;
    }
    static List<Spec> readSaved(JsonValue data){List<Spec> specs=new ArrayList<>();Set<String> seen=new HashSet<>();for(JsonValue j:data.array()){if(specs.size()>=10000)break;var s=Spec.read(j);if(s.valid()&&seen.add(s.key()))specs.add(s);}return specs;}
    static JsonArray saveSpecs(Collection<? extends Entity> entities){JsonArray a=new JsonArray();for(Entity e:entities)if(e instanceof Mob m)a.add(m.spec.json());return a;}
    private final GeoArmor geo;
    private final Map<String,StaticLayer.Layer> models=new HashMap<>();
    private final Set<String> warnings=new HashSet<>();
    MobAssets(GeoArmor geo){this.geo=geo;}
    synchronized StaticLayer.Layer layer(String id)throws Exception {
        if(models.containsKey(id))return models.get(id);Binding b=BINDINGS.get(id);if(b==null)throw new IOException("Unknown mob");
        var entry=geo.assets.resources.get(Assets.resource(b.texture,"textures",".png"));if(entry==null)throw new IOException("Missing mob texture "+b.texture);
        String path=CitadelModel.PREFIX+"client/model/"+b.model+".class";
        try(var z=new ZipFile(entry.archive().toFile())){var e=z.getEntry(path);if(e==null||e.getSize()<0||e.getSize()>Assets.LIMIT)throw new IOException("Missing or oversized mob model "+path);try(var in=z.getInputStream(e)){byte[] bytes=in.readNBytes(Assets.LIMIT+1);if(bytes.length>Assets.LIMIT)throw new IOException("Oversized model");var l=CitadelModel.decode(bytes,b.model);models.put(id,l);return l;}}
    }
    List<Primitive> geometry(Spec s,Vector3 offset)throws Exception{
        if(!s.valid())throw new IOException("Invalid mob spec");Binding b=BINDINGS.get(s.id);StaticLayer.Layer l=layer(s.id);Texture t=geo.texture(b.texture);
        if(t.getWidth()*l.h()!=t.getHeight()*l.w())throw new IOException("Texture/model aspect mismatch");
        // Minecraft model-space origin is 24 pixels above ground, y down. Renderer faces south at yaw 0.
        Transform world=Transform.NONE.translate(0,1.5,0).scale(b.scale).rotateY(Math.PI-Math.toRadians(s.yaw)).translate(s.x+offset.x,s.y+offset.y,s.z+offset.z);
        List<Primitive> out=new ArrayList<>();emit(out,l.root(),t,l.w(),l.h(),world,b.hidden,0);if(out.isEmpty())throw new IOException("Empty mob geometry");return out;
    }
    static void emit(List<Primitive> out,StaticLayer.Part p,Texture t,int w,int h,Transform parent,Set<String> hidden,int depth)throws IOException{
        if(hidden.contains(p.name))return;if(depth>32||out.size()>50000)throw new IOException("Model complexity limit");Transform local=EquipmentArmor.local(p.pose).chain(parent);for(var c:p.cubes)EquipmentArmor.emit(out,c,t,w,h,local);for(var ch:p.children.values())emit(out,ch,t,w,h,local,hidden,depth+1);
    }
    synchronized void warn(String id,Exception e){if(warnings.add(id))Log.warn("Modded Assets mob: "+id+": "+e.getMessage());}
    final class Mob extends Entity {
        final Spec spec;
        Mob(Spec s){super(new Vector3(s.x,s.y,s.z));spec=s;}
        @Override public Collection<Primitive> primitives(Vector3 offset){try{return geometry(spec,offset);}catch(Exception e){warn(spec.id,e);return List.of();}}
        // Native serializer filters nulls; MobScene writes a dedicated plugin-data list.
        @Override public JsonValue toJson(){return null;}
    }
}
