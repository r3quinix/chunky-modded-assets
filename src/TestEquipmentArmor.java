package moddedassets;
import se.llbit.chunky.entity.*;
import se.llbit.chunky.resources.*;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import java.nio.file.*;
import java.util.*;
public class TestEquipmentArmor {
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        var path=Path.of(args[0]);var assets=new Assets(path,false);var geo=new GeoArmor(assets,path);var e=geo.equipment;
        var actor=new PlayerEntity(new UUID(0,495),new Vector3());for(String part:actor.partNames()){actor.pose.remove(part);actor.pose.add(part,Assets.array(0,0,0));}actor.pose.remove("all");actor.pose.add("all",Assets.array(0,0,0));
        Map<String,String> items=new TreeMap<>();EquipmentArmor.ALEX.forEach((name,c)->items.put(name,c.slot()));items.put("emu_leggings","legs");items.put("centipede_leggings","legs");items.put("crocodile_chestplate","chest");
        int passed=0,triangles=0;for(var entry:items.entrySet())try{
            String id="alexsmobs:"+entry.getKey(),slot=entry.getValue();var c=e.choose(id,slot);check(c!=null,"No choice for "+id);var t=e.armour(c,slot,actor,false,new Vector3());check(!t.isEmpty(),id);
            for(var p:t){var tr=(TexturedTriangle)p;check(tr.n.lengthSquared()>.99,"Degenerate triangle "+id);for(double v:new double[]{tr.t1u,tr.t2u,tr.t3u,tr.t1v,tr.t2v,tr.t3v})check(Double.isFinite(v)&&v>=0&&v<=1,"UV "+id);check(tr.bounds.ymin>-.7&&tr.bounds.ymax<3,"Bounds "+id);}
            actor.gear.add(slot,TestGeoArmor.item(id));String before=actor.gear.toCompactString();var wrapped=geo.wrap(actor);check(wrapped!=actor,"Wrapper "+id);check(wrapped.primitives(new Vector3()).size()>t.size(),"body retained "+id);check(before.equals(actor.gear.toCompactString()),"gear preserved");actor.gear.remove(slot);passed++;triangles+=t.size();System.out.println(id+": "+t.size()+" triangles");
        }catch(Exception|AssertionError ex){System.out.println("FAIL "+entry+": "+ex);ex.printStackTrace();}
        check(passed==items.size(),"Passed "+passed+" / "+items.size());
        // Vanilla wings have their own synthetic archive regression suite (TestElytra).
        check(e.choose("minecraft:elytra","chest")!=null,"Vanilla wing selection");
        check(e.choose("minecraft:diamond_chestplate","chest")==null,"Vanilla armour retained");check(e.choose("alexsmobs:fedora","feet")==null,"Wrong slot not imported");
        System.out.println("PASS "+passed+" Alex's Mobs items / "+triangles+" triangles; vanilla Elytra selection; original gear and vanilla fallback retained");
    }
}
