package moddedassets;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import se.llbit.nbt.*;
import se.llbit.json.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public class TestMobs {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static CompoundTag sample(String id,double x,double y,double z,float yaw,int age){var t=new CompoundTag();t.add("id",new StringTag(id));t.add("Pos",new ListTag(Tag.TAG_DOUBLE,List.of(new DoubleTag(x),new DoubleTag(y),new DoubleTag(z))));t.add("Rotation",new ListTag(Tag.TAG_FLOAT,List.of(new FloatTag(yaw),new FloatTag(0))));t.add("Age",new IntTag(age));return t;}
    static void nativeNbtRead()throws Exception {
        var root=new CompoundTag();root.add("Entities",new ListTag(Tag.TAG_COMPOUND,List.of(sample("alexsmobs:platypus",-3.5,65,7.25,90,0))));
        var bytes=new ByteArrayOutputStream();try(var out=new DataOutputStream(bytes)){new NamedTag("",root).write(out);}
        boolean reproduced=false;try{NamedTag.quickParse(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),Set.of(".Entities"));}catch(UnsupportedOperationException e){reproduced=true;}
        check(reproduced,"reproduce Test 1 immutable set failure");
        for(int i=0;i<2;i++){var tags=NamedTag.quickParse(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),MobAssets.entityTagNames());var t=tags.get(".Entities");check(t!=null&&t.isList()&&t.asList().size()==1,"actual NBT list");check(MobAssets.fromNbt(t.get(0),-1,0,-64,320)!=null,"actual saved mob");}
        System.out.println("PASS actual Chunky NBT quickParse: immutable-set failure reproduced, mutable requests read entity list twice");
    }
    public static void main(String[] args)throws Exception{
        nativeNbtRead();
        Path path=Path.of(args[0]);var m=new MobAssets(new GeoArmor(new Assets(path,false),path));int total=0;
        for(String id:new TreeSet<>(MobAssets.BINDINGS.keySet())){
            var n=sample(id,-3.5,65,7.25,90,0);var s=MobAssets.fromNbt(n,-1,0,-64,320);check(s!=null,"NBT "+id);check(MobAssets.fromNbt(n,0,0,-64,320)==null,"chunk filter");check(MobAssets.fromNbt(n,-1,0,70,320)==null,"height filter");check(MobAssets.fromNbt(sample(id,0,65,0,0,-1),0,0,-64,320)==null,"skip juvenile");
            check(MobAssets.Spec.read(s.json()).equals(s),"JSON round trip");var list=m.geometry(s,new Vector3(3.5,-65,-7.25));check(!list.isEmpty(),id);double minY=99,maxY=-99,minX=99,maxX=-99,minZ=99,maxZ=-99;
            for(var p:list){var t=(TexturedTriangle)p;check(t.n.lengthSquared()>.99,"normal");for(double v:new double[]{t.t1u,t.t2u,t.t3u,t.t1v,t.t2v,t.t3v})check(Double.isFinite(v)&&v>=0&&v<=1,"UV "+id);minY=Math.min(minY,t.bounds.ymin);maxY=Math.max(maxY,t.bounds.ymax);minX=Math.min(minX,t.bounds.xmin);maxX=Math.max(maxX,t.bounds.xmax);minZ=Math.min(minZ,t.bounds.zmin);maxZ=Math.max(maxZ,t.bounds.zmax);}
            check(minY>-.4&&minY<.4&&maxY<4,"ground/height "+id+" "+minY+" "+maxY);var bvh=new se.llbit.math.bvh.BinaryBVH(){};bvh.pack(new se.llbit.math.bvh.BinaryBVH.Leaf(list.toArray(Primitive[]::new)));check(Arrays.stream(bvh.packedPrimitives).mapToInt(a->a.length).sum()==list.size(),"BVH packing");int hits=0;for(int xx=-32;xx<=32;xx++)for(int yy=0;yy<=36;yy++){Ray ray=new Ray();ray.set(new Vector3(xx/16.,yy/16.,-4),new Vector3(0,0,1));ray.t=Double.POSITIVE_INFINITY;if(bvh.closestIntersection(ray))hits++;}check(hits>0,"Native ray hit");System.out.println(id+": "+hits+" BVH ray hits");total+=list.size();System.out.printf("%s: %d triangles; bounds x %.3f..%.3f y %.3f..%.3f z %.3f..%.3f%n",id,list.size(),minX,maxX,minY,maxY,minZ,maxZ);
            var mob=m.new Mob(s);var arr=MobAssets.saveSpecs(List.of(mob,mob));check(MobAssets.readSaved(arr).equals(List.of(s)),"dedup saved");check(mob.toJson()==null,"native serializer skip");
            var translated=m.geometry(s,new Vector3(13.5,-65,-7.25));check(Math.abs(((TexturedTriangle)translated.get(0)).bounds.xmin-((TexturedTriangle)list.get(0)).bounds.xmin-10)<1e-5,"position offset");
            var turn=new MobAssets.Spec(id,s.x(),s.y(),s.z(),0,s.key());var turned=m.geometry(turn,new Vector3(3.5,-65,-7.25));check(Math.abs(((TexturedTriangle)turned.get(0)).bounds.xmin-((TexturedTriangle)list.get(0)).bounds.xmin)>.0001,"yaw change");
        }
        check(MobAssets.fromNbt(sample("minecraft:cow",0,65,0,0,0),0,0,-64,320)==null,"unknown skipped");
        System.out.println("PASS "+MobAssets.BINDINGS.size()+" actual model textures/geometry, "+total+" native triangles, NBT filters, yaw/offset and scene snapshot records");
    }
}
