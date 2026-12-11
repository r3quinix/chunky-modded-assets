package moddedassets;
import se.llbit.chunky.entity.*;
import se.llbit.chunky.resources.*;
import se.llbit.math.*;
import se.llbit.math.primitive.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
public class TestElytra {
    static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception {
        Path temp=Files.createTempDirectory("elytra-test-");
        Path archive=temp.resolve("synthetic-texture.zip");
        try {
            // Test-only synthetic image, not a copy of Mojang art.
            var img=new BufferedImage(64,32,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<32;y++)for(int x=0;x<64;x++)img.setRGB(x,y,0xff778899);
            try(var z=new ZipOutputStream(Files.newOutputStream(archive))){z.putNextEntry(new ZipEntry(Assets.resource(Elytra.MODERN,"textures",".png")));ImageIO.write(img,"png",z);z.closeEntry();}
            var geo=new GeoArmor(new Assets(temp,false),temp);var tex=geo.elytra.texture();check(tex.getWidth()==64&&tex.getHeight()==32,"non-square texture retained");
            var p=new PlayerEntity(new UUID(0,1),new Vector3());
            for(String part:p.partNames()){p.pose.remove(part);p.pose.add(part,Assets.array(0,0,0));}
            p.pose.remove("all");p.pose.add("all",Assets.array(0,0,0));
            var g=Elytra.geometry(tex,p,false,new Vector3());check(g.size()==24,"two boxes");
            double minX=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY;
            for(var prim:g){var t=(TexturedTriangle)prim;minX=Math.min(minX,t.bounds.xmin);maxX=Math.max(maxX,t.bounds.xmax);check(t.bounds.zmin>.1,"behind actor");check(t.n.lengthSquared()>.99,"unit normals");for(double uv:new double[]{t.t1u,t.t2u,t.t3u,t.t1v,t.t2v,t.t3v})check(uv>=0&&uv<=1,"UV range");}
            check(Math.abs(minX+maxX)<1e-7,"symmetric wings");
            var offset=Elytra.geometry(tex,p,false,new Vector3(3,4,5));check(Math.abs(((TexturedTriangle)offset.get(0)).o.x-((TexturedTriangle)g.get(0)).o.x-3)<1e-7,"scene offset");
            var bare=p.primitives(new Vector3()).size();p.gear.add("chest",TestGeoArmor.item(Elytra.ID));String before=p.gear.toCompactString();
            check(geo.wrap(p).primitives(new Vector3()).size()==bare+24,"player wing dispatch, body retained");check(before.equals(p.gear.toCompactString()),"gear unchanged");
            var data=new se.llbit.json.JsonObject();data.add("position",new Vector3().toJson());data.add("gear",p.gear.copy());data.add("pose",p.pose.copy());data.add("invisible",true);var stand=new ArmorStand(data);
            check(geo.wrap(stand).primitives(new Vector3()).size()>=24,"stand wing dispatch");
            p.pose.remove("chest");p.pose.add("chest",Assets.array(.3,0,0));var bent=Elytra.geometry(tex,p,false,new Vector3());check(Math.abs(((TexturedTriangle)bent.get(0)).o.y-((TexturedTriangle)g.get(0)).o.y)>1e-5,"chest pose moves wing");
            var bvh=new se.llbit.math.bvh.BinaryBVH(){};bvh.pack(new se.llbit.math.bvh.BinaryBVH.Leaf(g.toArray(Primitive[]::new)));
            int hits=0;for(int x=-12;x<=12;x++)for(int y=4;y<=24;y++){var ray=new Ray();ray.set(new Vector3(x/16.,y/16.,2),new Vector3(0,0,-1));ray.t=Double.POSITIVE_INFINITY;if(bvh.closestIntersection(ray))hits++;}
            check(hits>0,"native BVH ray intersections");System.out.println("PASS: static wings, synthetic texture, UV bounds, symmetry, back attachment, offsets, actor dispatch, gear preservation, chest pose, native leaf packing; "+hits+" ray hits");
        }finally{Files.deleteIfExists(archive);Files.deleteIfExists(temp);}
    }
}
