package moddedassets;
import se.llbit.chunky.block.*;
import se.llbit.nbt.*;
import se.llbit.chunky.model.QuadModel;
import java.nio.file.*;
public class TestAssets {
  static void require(boolean b,String m){if(!b)throw new AssertionError(m);}
  static CompoundTag tag(String id,String variant){var t=new CompoundTag();t.add("Name",new StringTag(id));var p=new CompoundTag();if(!variant.isEmpty())for(String s:variant.split(",")){String[] kv=s.split("=",2);p.add(kv[0],new StringTag(kv[1]));}t.add("Properties",p);return t;}
  public static void main(String[] args)throws Exception {
    var a=new Assets(Path.of(args[0]),false);int ok=0,fail=0,priority=0,priorityFail=0;
    for(var state:a.states.entrySet()){
      String id=state.getKey();boolean target=id.matches("farmersdelight:(wild_.*|.*tomatoes.*|cabbages|onions|rice|rice_panicles|.*mushroom_colony|sandy_shrub|rich_soil.*|organic_compost|.*_crate|.*_bale|rice_bag)");
      for(var variant:state.getValue().get("variants").object()){
        var b=a.getBlockByTag(id,tag(id,variant.name));if(b instanceof ModelBlock m&&m.getModel() instanceof QuadModel q){require(q.getQuads().length==q.getTextures().length,"mismatched textures");for(var quad:q.getQuads())require(Double.isFinite(quad.surfaceArea())&&quad.surfaceArea()>0,"invalid geometry");ok++;if(target)priority++;}else{fail++;if(target){priorityFail++;System.out.println("PRIORITY FAILED "+id+" "+variant.name);}}
      }
    }
    System.out.printf("Indexed %d IDs; compiled %d variants, unsupported %d; priority %d passed / %d failed%n",a.states.size(),ok,fail,priority,priorityFail);
    require(priorityFail==0,"priority variant failure");require(a.getBlockByTag("minecraft:stone",tag("minecraft:stone",""))==null,"vanilla interception");
    var b=(ModelBlock)a.getBlockByTag("farmersdelight:tomatoes",tag("farmersdelight:tomatoes","age=3,ropelogged=true"));require(((QuadModel)b.getModel()).getQuads().length==10,"rope geometry");
    var c=(ModelBlock)a.getBlockByTag("farmersdelight:rich_soil",tag("farmersdelight:rich_soil",""));require(((QuadModel)c.getModel()).getQuads().length==6,"cube geometry");
    // Exercise real BlockSpec dispatch (no Chunky GUI needed), and real quad intersection.
    BlockSpec.blockProviders.add(0,a);
    require(new BlockSpec(tag("farmersdelight:rice_panicles","age=3")).toBlock() instanceof Assets.ImportedBlock,"provider dispatch");
    BlockSpec.blockProviders.remove(a);
    require(a.getBlockByTag("farmersdelight:rice_panicles",tag("farmersdelight:rice_panicles","age=99"))==null,"unknown state fallback");
    var hiding=new Assets(Path.of(args[0]),true);
    require(hiding.getBlockByTag("farmersdelight:rice_panicles",tag("farmersdelight:rice_panicles","age=99"))==se.llbit.chunky.block.minecraft.Air.INSTANCE,"optional hide");
    var ray=new se.llbit.math.Ray();ray.set(new se.llbit.math.Vector3(.5,.5,.01),new se.llbit.math.Vector3(0,0,1));
    // Start inside the block, direction toward the outward-facing north face from the outside instead.
    ray.set(new se.llbit.math.Vector3(.5,.5,0),new se.llbit.math.Vector3(0,0,1));
    require(c.getModel().intersect(ray,null),"real cube face hit");
    var q=(QuadModel)((ModelBlock)a.getBlockByTag("farmersdelight:wild_cabbages",tag("farmersdelight:wild_cabbages",""))).getModel();
    require(q.getQuads().length==4,"cross geometry");
    boolean transparent=false,opaque=false;for(int pixel:q.getTextures()[0].getBitmap().data){transparent|=(pixel>>>24)==0;opaque|=(pixel>>>24)==255;}
    require(transparent&&opaque,"real plant alpha mask");
    int hits=0,misses=0;for(int i=1;i<16;i++)for(int j=1;j<16;j++){ray.set(new se.llbit.math.Vector3(i/16.,j/16.,0),new se.llbit.math.Vector3(0,0,1));if(q.intersect(ray,null))hits++;else misses++;}
    require(hits>0&&misses>0,"real plant intersection and cutout gaps");
    System.out.println("Actual CPU quad intersections: "+hits+" plant hits, "+misses+" misses");
    System.out.println("All priority tests passed");
  }
}
