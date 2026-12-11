package moddedassets;

import se.llbit.chunky.block.*;
import se.llbit.chunky.block.minecraft.Air;
import se.llbit.chunky.model.*;
import se.llbit.chunky.resources.*;
import se.llbit.json.*;
import se.llbit.math.*;
import se.llbit.nbt.Tag;
import se.llbit.log.Log;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Asset-only importer. No mod classes are loaded. */
public final class Assets implements BlockProvider {
    record Entry(Path archive,String name) {}
    record Model(Map<String,String> textures,JsonArray elements) {}
    final Map<String,Entry> resources=new HashMap<>();
    final Map<String,JsonObject> states=new TreeMap<>();
    final Map<String,Model> models=new HashMap<>();
    final Map<String,Texture> textures=new HashMap<>();
    final Map<String,ImportedModel> meshes=new HashMap<>();
    final Set<String> warned=new HashSet<>();
    final boolean hide;
    static final int LIMIT=8*1024*1024;
    public Assets(Path dir,boolean hide)throws IOException {
        this.hide=hide;
        try(var paths=Files.list(dir)) {
            for(Path path:paths.filter(Files::isRegularFile).filter(p->p.toString().endsWith(".jar")||p.toString().endsWith(".zip")).sorted().toList()) {
                try(ZipFile zip=new ZipFile(path.toFile())) {
                    var entries=zip.entries();while(entries.hasMoreElements()) {
                        var e=entries.nextElement();String n=e.getName();
                        if(!e.isDirectory()&&n.matches("assets/[a-z0-9_.-]+/(blockstates/.*\\.json|equipment/.*\\.json|models/.*\\.json|geo/.*\\.json|textures/.*\\.png)")&&e.getSize()>=0&&e.getSize()<=LIMIT)resources.put(n,new Entry(path,n));
                    }
                }catch(IOException e){Log.warn("Modded Assets: skipping archive "+path+": "+e.getMessage());}
            }
        }
        for(String key:resources.keySet())if(key.contains("/blockstates/")&&!key.startsWith("assets/minecraft/")) {
            String[] p=key.split("/",4);String id=p[1]+":"+p[3].substring(0,p[3].length()-5);
            try{states.put(id,readJson(key));}catch(Exception e){warn(id,e);}
        }
    }
    @Override public Collection<String> getSupportedBlocks(){return Collections.unmodifiableSet(states.keySet());}
    void warn(String id,Exception e){if(warned.add(id))Log.warn("Modded Assets: "+id+": "+e.getMessage());}
    byte[] read(String key)throws IOException {
        Entry ref=resources.get(key);if(ref==null)throw new IOException("Missing asset "+key);
        try(ZipFile z=new ZipFile(ref.archive.toFile());InputStream in=z.getInputStream(z.getEntry(ref.name))) {
            byte[] b=in.readNBytes(LIMIT+1);if(b.length>LIMIT)throw new IOException("Asset too large");return b;
        }
    }
    static JsonObject parse(byte[] b)throws Exception {try(var p=new JsonParser(new ByteArrayInputStream(b))){var v=p.parse();if(!v.isObject())throw new IOException("Expected JSON object");return v.object();}}
    JsonObject readJson(String k)throws Exception{return parse(read(k));}
    static String id(String s){return s.contains(":")?s:"minecraft:"+s;}
    static String resource(String id,String dir,String ext){String[] p=id(id).split(":",2);return "assets/"+p[0]+"/"+dir+"/"+p[1]+ext;}
    @Override public synchronized Block getBlockByTag(String id,Tag tag) {
        if(!states.containsKey(id))return null;
        try {
            var props=BlockSpec.getPropertiesTag(tag);var selected=selectModels(states.get(id),k->props.get(k).stringValue(""));
            String key=id+"/"+selected.toCompactString();var mesh=meshes.get(key);
            if(mesh==null){mesh=compileModels(selected);meshes.put(key,mesh);}
            return new ImportedBlock(id,mesh);
        }catch(Exception e){warn(id,e);return hide?Air.INSTANCE:null;}
    }
    static JsonObject select(JsonObject state,java.util.function.Function<String,String> prop)throws IOException {
        var variants=state.get("variants");if(!variants.isObject())throw new IOException("Multipart/custom blockstate not supported");
        JsonValue best=null;int specificity=-1;
        for(var v:variants.object()) {
            boolean match=true;int n=0;
            if(!v.name.isEmpty())for(String condition:v.name.split(",")) {
                String[] kv=condition.split("=",2);if(kv.length!=2||!Arrays.asList(kv[1].split("\\|")).contains(prop.apply(kv[0]))){match=false;break;}n++;
            }
            if(match&&n>specificity){best=v.value;specificity=n;}
        }
        if(best==null)throw new IOException("No matching blockstate variant");
        if(best.isArray()){if(best.array().isEmpty())throw new IOException("Empty variants");best=best.array().get(0);}
        if(!best.isObject())throw new IOException("Invalid variant");return best.object();
    }
    static JsonArray selectModels(JsonObject state,java.util.function.Function<String,String> prop)throws IOException {
        var result=new JsonArray();
        if(state.get("variants").isObject()){result.add(select(state,prop));return result;}
        var multipart=state.get("multipart");if(!multipart.isArray()||multipart.array().size()>128)throw new IOException("Unsupported blockstate");
        for(var entry:multipart.array()){
            if(!entry.isObject())throw new IOException("Invalid multipart entry");
            var when=entry.object().get("when");if(!when.isUnknown()&&!matches(when,prop,0))continue;
            var apply=entry.object().get("apply");if(apply.isArray()){if(apply.array().isEmpty())throw new IOException("Empty multipart apply");apply=apply.array().get(0);}
            if(!apply.isObject())throw new IOException("Invalid multipart apply");result.add(apply);
        }
        if(result.isEmpty())throw new IOException("No matching multipart models");return result;
    }
    static boolean matches(JsonValue condition,java.util.function.Function<String,String> prop,int depth)throws IOException {
        if(depth>16||!condition.isObject())throw new IOException("Invalid multipart condition");
        for(var member:condition.object()){
            if(member.name.equals("OR")||member.name.equals("AND")){
                if(!member.value.isArray()||member.value.array().isEmpty())throw new IOException("Invalid multipart logical condition");
                boolean and=member.name.equals("AND"),matched=and;
                for(var child:member.value.array()){boolean m=matches(child,prop,depth+1);matched=and?matched&&m:matched||m;}
                if(!matched)return false;
            }else{
                String value=member.value.stringValue("");String actual=prop.apply(member.name);
                if(value.isEmpty()||actual.isEmpty())return false;
                boolean neg=value.startsWith("!");if(neg)value=value.substring(1);
                if(Arrays.asList(value.split("\\|",-1)).contains(actual)==neg)return false;
            }
        }return true;
    }
    ImportedModel compileModels(JsonArray selected)throws Exception {
        if(selected.size()==1)return compile(selected.get(0).object());
        List<Quad> q=new ArrayList<>();List<Texture> t=new ArrayList<>();List<Tint> tint=new ArrayList<>();
        for(var v:selected){var m=compile(v.object());Collections.addAll(q,m.q);Collections.addAll(t,m.t);Collections.addAll(tint,m.tint);if(q.size()>8192)throw new IOException("Multipart geometry limit");}
        return new ImportedModel(q.toArray(Quad[]::new),t.toArray(Texture[]::new),tint.toArray(Tint[]::new),false);
    }
    Model resolve(String name,Set<String> visiting)throws Exception {
        name=id(name);if(models.containsKey(name))return models.get(name);
        if(visiting.size()>=32||!visiting.add(name))throw new IOException("Model inheritance cycle/depth limit");
        try {
            String path=resource(name,"models",".json");JsonObject j=resources.containsKey(path)?readJson(path):template(name);
            if(!j.get("loader").isUnknown())throw new IOException("Custom model loader");
            Map<String,String> tex=new HashMap<>();JsonArray elements=null;
            String parent=j.get("parent").stringValue("");if(!parent.isEmpty()){
                // thin_block supplies display metadata; the child supplies its own complete mesh.
                if(!(id(parent).equals("minecraft:block/thin_block")&&j.get("elements").isArray()&&!resources.containsKey(resource(parent,"models",".json")))){var p=resolve(parent,visiting);tex.putAll(p.textures);elements=p.elements;}
            }
            for(var m:j.get("textures").object())tex.put(m.name,m.value.stringValue(""));
            if(j.get("elements").isArray())elements=j.get("elements").array();
            var result=new Model(Map.copyOf(tex),elements);models.put(name,result);return result;
        }finally{visiting.remove(name);}
    }
    static JsonArray array(double... vals){var a=new JsonArray();for(double v:vals)a.add(v);return a;}
    static JsonObject element(double[] from,double[] to,String[] faces,String[] keys){var e=new JsonObject();e.add("from",array(from));e.add("to",array(to));var f=new JsonObject();for(int i=0;i<faces.length;i++){var v=new JsonObject();v.add("texture","#"+keys[i]);f.add(faces[i],v);}e.add("faces",f);return e;}
    static final String[] FACES={"down","up","north","south","west","east"};
    static JsonObject template(String name)throws IOException {
        if(!name.startsWith("minecraft:block/"))throw new IOException("Missing model "+name);
        String kind=name.substring("minecraft:block/".length());var j=new JsonObject();var es=new JsonArray();
        switch(kind){
            case "block": return j;
            case "cross": {
                for(int i=0;i<2;i++){var e=element(i==0?new double[]{.8,0,8}:new double[]{8,0,.8},i==0?new double[]{15.2,16,8}:new double[]{8,16,15.2},i==0?new String[]{"north","south"}:new String[]{"west","east"},new String[]{"cross","cross"});var r=new JsonObject();r.add("origin",array(8,8,8));r.add("axis","y");r.add("angle",45);r.add("rescale",true);e.add("rotation",r);for(var face:e.get("faces").object())face.value.object().add("uv",array(0,0,16,16));es.add(e);}break;}
            case "crop": {
                for(int i:new int[]{4,12}){es.add(element(new double[]{0,0,i},new double[]{16,16,i},new String[]{"north","south"},new String[]{"crop","crop"}));es.add(element(new double[]{i,0,0},new double[]{i,16,16},new String[]{"west","east"},new String[]{"crop","crop"}));}break;}
            default: {
                String[] keys=switch(kind){case "cube_all"->new String[]{"all","all","all","all","all","all"};case "cube_bottom_top"->new String[]{"bottom","top","side","side","side","side"};case "cube_column"->new String[]{"end","end","side","side","side","side"};case "cube_column_horizontal"->new String[]{"side","side","end","end","side","side"};case "cube"->FACES;case "orientable"->new String[]{"top","top","front","side","side","side"};case "orientable_with_bottom"->new String[]{"bottom","top","front","side","side","side"};default->throw new IOException("Unsupported vanilla parent "+name);};
                // Horizontal column texture orientation follows the vanilla template's end axis (Y), rotated side UVs.
                if(kind.equals("cube_column_horizontal"))keys=new String[]{"end","end","side","side","side","side"};
                var e=element(new double[]{0,0,0},new double[]{16,16,16},FACES,keys);if(kind.equals("cube_column_horizontal"))for(String face:new String[]{"north","south","east","west"})e.get("faces").object().get(face).object().add("rotation",90);es.add(e);
            }
        }
        j.add("elements",es);return j;
    }
    static String textureId(Map<String,String> map,String name)throws IOException {
        Set<String> seen=new HashSet<>();while(name.startsWith("#")){if(!seen.add(name))throw new IOException("Texture alias cycle");name=map.getOrDefault(name.substring(1),"");}if(name.isEmpty())throw new IOException("Unresolved texture alias");return id(name);
    }
    Texture texture(String name)throws Exception {
        if(textures.containsKey(name))return textures.get(name);
        byte[] bytes=read(resource(name,"textures",".png"));
        try(ImageInputStream in=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(in);if(!readers.hasNext())throw new IOException("Invalid PNG "+name);ImageReader reader=readers.next();
            try{reader.setInput(in);int w=reader.getWidth(0),h=reader.getHeight(0);if(w<=0||h<=0||w>2048||h>2048||(long)w*h>4_194_304)throw new IOException("Texture too large "+name);var image=reader.read(0); // static first frame for vertically stacked square textures
                int frameH=h>w&&h%w==0?w:h;var b=new BitmapImage(w,frameH);image.getRGB(0,0,w,frameH,b.data,0,w);
                // This first importer supports opaque and cutout assets only. Preserve holes, make visible texels opaque.
                for(int i=0;i<b.data.length;i++)if((b.data[i]>>>24)!=0)b.data[i]|=0xff000000;
                Texture t=new Texture(b);textures.put(name,t);return t;
            }finally{reader.dispose();}
        }
    }
    static double[] vec(JsonValue j,int size)throws IOException {if(!j.isArray()||j.array().size()!=size)throw new IOException("Invalid vector");double[] a=new double[size];for(int i=0;i<size;i++){a[i]=j.array().get(i).doubleValue(Double.NaN);if(!Double.isFinite(a[i])||Math.abs(a[i])>128)throw new IOException("Invalid coordinate");}return a;}
    static Vector3 v(double x,double y,double z){return new Vector3(x,y,z);}
    static Vector3 rotate(Vector3 p,double[] origin,String axis,double deg,boolean rescale)throws IOException {
        double x=p.x-origin[0],y=p.y-origin[1],z=p.z-origin[2],a=Math.toRadians(deg),c=Math.cos(a),s=Math.sin(a),k=rescale?1/Math.abs(c):1;
        if(!Double.isFinite(k)||k>4)throw new IOException("Invalid rescale rotation");
        var q=switch(axis){case "x"->v(x,k*(y*c-z*s),k*(y*s+z*c));case "y"->v(k*(x*c+z*s),y,k*(-x*s+z*c));case "z"->v(k*(x*c-y*s),k*(x*s+y*c),z);default->throw new IOException("Invalid rotation axis");};q.add(origin[0],origin[1],origin[2]);return q;
    }
    static Vector3[] corners(String face,double[] a,double[] b)throws IOException {
        double x=a[0],y=a[1],z=a[2],X=b[0],Y=b[1],Z=b[2];
        return switch(face){case "north"->new Vector3[]{v(X,y,z),v(x,y,z),v(X,Y,z)};case "south"->new Vector3[]{v(x,y,Z),v(X,y,Z),v(x,Y,Z)};case "west"->new Vector3[]{v(x,y,z),v(x,y,Z),v(x,Y,z)};case "east"->new Vector3[]{v(X,y,Z),v(X,y,z),v(X,Y,Z)};case "up"->new Vector3[]{v(x,Y,Z),v(X,Y,Z),v(x,Y,z)};case "down"->new Vector3[]{v(x,y,z),v(X,y,z),v(x,y,Z)};default->throw new IOException("Invalid face "+face);};
    }
    static double[] defaultUV(String f,double[] a,double[] b)throws IOException {return switch(f){case "north"->new double[]{16-b[0],16-b[1],16-a[0],16-a[1]};case "south"->new double[]{a[0],16-b[1],b[0],16-a[1]};case "west"->new double[]{a[2],16-b[1],b[2],16-a[1]};case "east"->new double[]{16-b[2],16-b[1],16-a[2],16-a[1]};case "up"->new double[]{a[0],a[2],b[0],b[2]};case "down"->new double[]{a[0],16-b[2],b[0],16-a[2]};default->throw new IOException("Invalid face");};}
    static Vector3[] rotateUV(Vector3[] p,int degrees)throws IOException {
        if(degrees%90!=0)throw new IOException("Invalid UV rotation");int n=Math.floorMod(degrees/90,4);for(int i=0;i<n;i++){var fourth=new Vector3(p[1]);fourth.add(p[2]);fourth.sub(p[0]);p=new Vector3[]{p[1],fourth,p[0]};}return p;
    }
    ImportedModel compile(JsonObject variant)throws Exception {
        if(variant.get("uvlock").boolValue(false))throw new IOException("UV lock not supported");
        var model=resolve(variant.get("model").stringValue(""),new HashSet<>());if(model.elements==null||model.elements.isEmpty())throw new IOException("No static elements");
        if(model.elements.size()>128)throw new IOException("Too many elements");
        int rx=variant.get("x").intValue(0),ry=variant.get("y").intValue(0);if(rx%90!=0||ry%90!=0)throw new IOException("Invalid blockstate rotation");
        List<Quad> quads=new ArrayList<>();List<Texture> tex=new ArrayList<>();List<Tint> tints=new ArrayList<>();
        boolean fullCube=model.elements.size()==1;
        for(var element:model.elements){var e=element.object();double[] a=vec(e.get("from"),3),b=vec(e.get("to"),3);var r=e.get("rotation");fullCube&=Arrays.equals(a,new double[]{0,0,0})&&Arrays.equals(b,new double[]{16,16,16})&&!r.isObject()&&e.get("faces").object().size()==6;
            for(var face:e.get("faces").object()){
                var f=face.value.object();var p=corners(face.name,a,b);var uv=f.get("uv").isArray()?vec(f.get("uv"),4):defaultUV(face.name,a,b);p=rotateUV(p,f.get("rotation").intValue(0));
                for(int i=0;i<3;i++){if(r.isObject()){var rr=r.object();p[i]=rotate(p[i],vec(rr.get("origin"),3),rr.get("axis").stringValue(""),rr.get("angle").doubleValue(0),rr.get("rescale").boolValue(false));}p[i]=rotate(p[i],new double[]{8,8,8},"x",-rx,false);p[i]=rotate(p[i],new double[]{8,8,8},"y",-ry,false);p[i].scale(1./16);}
                var u=new Vector3();u.sub(p[1],p[0]);var w=new Vector3();w.sub(p[2],p[0]);if(u.lengthSquared()<1e-12||w.lengthSquared()<1e-12)continue;
                Texture t=texture(textureId(model.textures,f.get("texture").stringValue("")));quads.add(new Quad(p[0],p[1],p[2],new Vector4(uv[0]/16,uv[2]/16,1-uv[3]/16,1-uv[1]/16)));tex.add(t);tints.add(f.get("tintindex").intValue(-1)>=0?Tint.BIOME_GRASS:Tint.NONE);
            }
        }
        if(quads.isEmpty())throw new IOException("Empty model");if(fullCube)for(Texture t:tex)for(int pix:t.getBitmap().data)if((pix>>>24)!=255){fullCube=false;break;}
        return new ImportedModel(quads.toArray(Quad[]::new),tex.toArray(Texture[]::new),tints.toArray(Tint[]::new),fullCube);
    }
    static final class ImportedModel extends QuadModel {
        final Quad[] q;final Texture[] t;final Tint[] tint;final boolean full;
        ImportedModel(Quad[] q,Texture[] t,Tint[] tint,boolean full){this.q=q;this.t=t;this.tint=tint;this.full=full;}
        public Quad[] getQuads(){return q;}public Texture[] getTextures(){return t;}public Tint[] getTints(){return tint;}
    }
    static final class ImportedBlock extends AbstractModelBlock {
        ImportedBlock(String id,ImportedModel m){super(id,m.t[0]);model=m;solid=m.full; /* local quads remain non-opaque to preserve their textures */}
    }
}
