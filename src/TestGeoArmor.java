package moddedassets;
import se.llbit.chunky.entity.*;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import se.llbit.math.bvh.BVH;
import se.llbit.json.*;
import java.nio.file.*;
import java.util.*;
public class TestGeoArmor {
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    static JsonObject item(String id){var j=new JsonObject();j.add("id",id);return j;}
    public static void main(String[] args)throws Exception{
        Path dir=Path.of(args[0]);var assets=new Assets(dir,false);var geo=new GeoArmor(assets,dir);
        String[] sets={"paladin_armor","crusader_armor","netherite_crusader_armor","priest_robe","prior_robe","netherite_prior_robe"};
        var actor=new PlayerEntity(new UUID(0,495),new Vector3(0,0,0));
        for(String part:actor.partNames()){actor.pose.remove(part);actor.pose.add(part,Assets.array(0,0,0));}
        actor.pose.remove("all");actor.pose.add("all",Assets.array(0,0,0));
        int slots=0,total=0;Set<Object> textures=Collections.newSetFromMap(new IdentityHashMap<>());
        for(String set:sets){
            for(String slot:GeoArmor.SLOTS){String id="paladins:"+set+"_"+slot;var b=geo.binding(id,slot);check(b!=null,"No binding "+id);var triangles=geo.armour(b,slot,actor,false,new Vector3());
                check(!triangles.isEmpty()&&triangles.size()%12==0,"cube faces "+id);
                for(Primitive p:triangles){var t=(TexturedTriangle)p;check(Double.isFinite(t.n.x)&&Double.isFinite(t.n.y)&&Double.isFinite(t.n.z)&&t.n.lengthSquared()>.99,"normal");check(t.bounds.xmin>=-1&&t.bounds.xmax<=1&&t.bounds.ymin>-.2&&t.bounds.ymax<2.5,"bounds "+id);for(double uv:new double[]{t.t1u,t.t2u,t.t3u,t.t1v,t.t2v,t.t3v})check(uv>=0&&uv<=1,"UV");textures.add(t.material.texture);}
                slots++;total+=triangles.size();System.out.println(id+": "+triangles.size()+" triangles");
            }
        }
        // Validate all 24 shared-model bindings independently of the optional Rogues archive.
        for(String set:List.of("warrior_armor","berserker_armor","netherite_berserker_armor","rogue_armor","assassin_armor","netherite_assassin_armor")){
            String model=set.contains("warrior")||set.contains("berserker")?"warrior_armor":"rogue_armor";
            for(String slot:GeoArmor.SLOTS){var b=geo.binding("rogues:"+set+"_"+slot,slot);
                check(b!=null&&b.model().equals("rogues:"+model)&&b.texture().equals("rogues:armor/"+set),"Rogues shared-model binding "+set+" "+slot);}
        }
        System.out.println("PASS: 24 Rogues item-to-model bindings (not geometry tests)");
        check(textures.size()==6,"Six distinct texture objects");check(geo.models.size()==2,"Two shared geometry files");
        check(geo.binding("minecraft:iron_helmet","head")==null,"Vanilla unchanged");check(geo.binding("other:missing_helmet","head")==null,"Unsupported unchanged");
        actor.gear.add("head",item("paladins:paladin_armor_head"));String before=actor.gear.toCompactString();var head=geo.armour(geo.binding("paladins:paladin_armor_head","head"),"head",actor,false,new Vector3());
        actor.pose.remove("head");actor.pose.add("head",Assets.array(0,.6,0));var turned=geo.armour(geo.binding("paladins:paladin_armor_head","head"),"head",actor,false,new Vector3());check(Math.abs(((TexturedTriangle)head.get(0)).o.x-((TexturedTriangle)turned.get(0)).o.x)>1e-4,"Pose changes geometry");
        var shifted=geo.armour(geo.binding("paladins:paladin_armor_head","head"),"head",actor,false,new Vector3(5,4,3));check(Math.abs(((TexturedTriangle)shifted.get(0)).o.x-((TexturedTriangle)turned.get(0)).o.x-5)<1e-7,"Scene offset");
        var wrapped=geo.wrap(actor);check(wrapped!=actor,"Actor wrapper");var all=wrapped.primitives(new Vector3());check(all.size()>turned.size(),"Player body retained");check(before.equals(actor.gear.toCompactString()),"Original gear unchanged");
        var data=new JsonObject();data.add("position",new Vector3().toJson());data.add("gear",actor.gear.copy());data.add("pose",actor.pose.copy());data.add("invisible",true);var stand=new ArmorStand(data);var wrappedStand=geo.wrap(stand);var standTriangles=wrappedStand.primitives(new Vector3());check(standTriangles.size()>=head.size(),"Armour stand imported");
        // Check mapping fallbacks without changing the actual assets or game world.
        Path temp=Files.createTempDirectory("chunky-armor-mapping-test-");
        try {Files.writeString(temp.resolve("armor-mappings.json"),"{\"test:custom\":{\"model\":\"paladins:paladin_armor\",\"texture\":\"paladins:armor/crusader_armor\"}}");
            var custom=new GeoArmor(assets,temp);check(custom.binding("test:custom_helmet","head").texture().equals("paladins:armor/crusader_armor"),"User mapping");
            check(custom.binding("paladins:paladin_armor_helmet","head")!=null,"Generic slot suffix");
        }finally{Files.deleteIfExists(temp.resolve("armor-mappings.json"));Files.deleteIfExists(temp);}
        var plain=new PlayerEntity(new UUID(0,496),new Vector3());check(geo.wrap(plain)==plain,"Unmodified player bypasses adapter");
        geo.register();check(BVH.Factory.getImplementation(GeoArmor.BUILDER).getName().equals(GeoArmor.BUILDER),"Registered BVH method");
        se.llbit.math.bvh.BinaryBVH nativeBvh;
        if(Boolean.getBoolean("chunky.moddedAssets.testStubs")){
            // Exercise the real packing and intersection code without initializing Chunky's
            // full application thread pool and other missing runtime dependencies.
            nativeBvh=new se.llbit.math.bvh.BinaryBVH(){};
            nativeBvh.pack(new se.llbit.math.bvh.BinaryBVH.Leaf(standTriangles.toArray(Primitive[]::new)));
            System.out.println("Test-only dependencies: native leaf packing, not full SAH_MA build");
        }else try(var task=se.llbit.util.TaskTracker.NONE.task("Test armour BVH")){
            var bvh=BVH.Factory.create(GeoArmor.BUILDER,List.of(stand),new Vector3(),task);
            check(bvh instanceof se.llbit.math.bvh.BinaryBVH,"Native BinaryBVH for GPU export");nativeBvh=(se.llbit.math.bvh.BinaryBVH)bvh;
        }
        int n=Arrays.stream(nativeBvh.packedPrimitives).mapToInt(a->a.length).sum();
        check(n==standTriangles.size(),"All triangles packed");
        int hits=0;for(int x=-10;x<=10;x++)for(int y=24;y<35;y++){
            var ray=new Ray();ray.set(new Vector3(x/32.,y/16.,-2),new Vector3(0,0,1));ray.t=Double.POSITIVE_INFINITY;
            if(nativeBvh.closestIntersection(ray))hits++;
        }
        check(hits>0,"Native BVH armour ray hit");System.out.println("Native BVH: "+n+" triangles, "+hits+" ray hits");
        System.out.printf("PASS: %d equipment pieces, %d triangles, two models, six textures; poses, scene offsets, native player/stand primitive generation and BVH registration%n",slots,total);
    }
}
