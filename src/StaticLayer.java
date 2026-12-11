package moddedassets;

import java.io.*;
import java.util.*;

/** Reads only straight-line constant model-builder instructions. Never loads a mod class.
 * Unsupported instructions, methods, descriptors or excessive sizes fail closed. */
final class StaticLayer {
    record Cube(double[] box,int u,int v,boolean mirror,double inflate){}
    static final class Part {
        final String name; final double[] pose; final List<Cube> cubes;
        final Map<String,Part> children=new LinkedHashMap<>();
        Part(String name,double[] pose,List<Cube> cubes){this.name=name;this.pose=pose;this.cubes=cubes;}
    }
    record Layer(Part root,int w,int h){}
    static final class Builder {int u,v;boolean mirror;final List<Cube> cubes=new ArrayList<>();}
    static final class Deform {double value;Deform(double v){value=v;}}
    record Ref(int tag,int a,int b){}
    final Object[] cp;
    final byte[] code;
    final int localCount;
    StaticLayer(byte[] bytes,String method)throws IOException{this(bytes,method,false);}
    StaticLayer(byte[] bytes,String method,boolean constructor)throws IOException{
        var in=new DataInputStream(new ByteArrayInputStream(bytes));
        if(in.readInt()!=0xcafebabe)throw new IOException("Not a class file");in.readUnsignedShort();in.readUnsignedShort();
        cp=new Object[in.readUnsignedShort()];
        for(int i=1;i<cp.length;i++){
            int tag=in.readUnsignedByte();switch(tag){
                case 1->cp[i]=in.readUTF();case 3->cp[i]=in.readInt();case 4->cp[i]=in.readFloat();
                case 5,6->{in.readLong();i++;}case 7,8,16,19,20->cp[i]=new Ref(tag,in.readUnsignedShort(),0);
                case 9,10,11,12,17,18->cp[i]=new Ref(tag,in.readUnsignedShort(),in.readUnsignedShort());
                case 15->{in.readUnsignedByte();in.readUnsignedShort();}default->throw new IOException("Constant pool tag "+tag);
            }
        }
        in.skipNBytes(6);in.skipNBytes(2L*in.readUnsignedShort());int fields=in.readUnsignedShort();for(int i=0;i<fields;i++){in.skipNBytes(6);skipAttrs(in);}
        int methods=in.readUnsignedShort();byte[] selected=null;int locals=0;
        for(int i=0;i<methods;i++){
            int flags=in.readUnsignedShort();String name=str(in.readUnsignedShort()),desc=str(in.readUnsignedShort());int attrs=in.readUnsignedShort();
            for(int j=0;j<attrs;j++){String attr=str(in.readUnsignedShort());int len=in.readInt();if(len<0||len>Assets.LIMIT)throw new IOException("Attribute size");
                byte[] data=in.readNBytes(len);if(data.length!=len)throw new EOFException();
                if(name.equals(method)&&attr.equals("Code")&&(constructor?((flags&8)==0&&desc.equals("()V")):((flags&8)!=0&&desc.equals("(Lnet/minecraft/client/model/geom/builders/CubeDeformation;)Lnet/minecraft/client/model/geom/builders/LayerDefinition;")))){
                    var d=new DataInputStream(new ByteArrayInputStream(data));d.readUnsignedShort();locals=d.readUnsignedShort();int n=d.readInt();if(n<1||n>30000||locals>128)throw new IOException("Model code size");selected=d.readNBytes(n);if(selected.length!=n||d.readUnsignedShort()!=0)throw new IOException("Unsupported exception handlers");
                }
            }
        }
        if(selected==null)throw new IOException("No supported static layer method");code=selected;localCount=locals;
    }
    static void skipAttrs(DataInputStream in)throws IOException{int n=in.readUnsignedShort();for(int j=0;j<n;j++){in.readUnsignedShort();int len=in.readInt();if(len<0||len>Assets.LIMIT)throw new IOException("Attribute size");in.skipNBytes(len);}}
    String str(int i)throws IOException{if(i<1||i>=cp.length||!(cp[i] instanceof String s))throw new IOException("Bad string reference");return s;}
    Ref ref(int i,int tag)throws IOException{if(i<1||i>=cp.length||!(cp[i] instanceof Ref r)||r.tag!=tag)throw new IOException("Bad reference");return r;}
    Object constant(int i)throws IOException{if(i<1||i>=cp.length)throw new IOException("Bad constant");Object x=cp[i];if(x instanceof Number)return x;if(x instanceof Ref r&&r.tag==8)return str(r.a);throw new IOException("Unsupported constant");}
    static double num(Object o){return ((Number)o).doubleValue();}
    static double[] vals(Object[] a,int n){double[] v=new double[n];for(int i=0;i<n;i++){v[i]=num(a[i]);if(!Double.isFinite(v[i])||Math.abs(v[i])>256)throw new IllegalArgumentException("Coordinate limit");}return v;}
    static Part humanoid(double inflate){
        Part root=new Part("root",new double[6],List.of());
        // Minecraft humanoid layer's conventional boxes; use same UVs on mirrored limbs.
        base(root,"head",0,0,0,-4,-8,-4,8,8,8,0,0,false,inflate);
        base(root,"hat",0,0,0,-4,-8,-4,8,8,8,32,0,false,inflate+.5);
        base(root,"body",0,0,0,-4,0,-2,8,12,4,16,16,false,inflate);
        base(root,"right_arm",-5,2,0,-3,-2,-2,4,12,4,40,16,false,inflate);
        base(root,"left_arm",5,2,0,-1,-2,-2,4,12,4,40,16,true,inflate);
        base(root,"right_leg",-1.9,12,0,-2,0,-2,4,12,4,0,16,false,inflate);
        base(root,"left_leg",1.9,12,0,-2,0,-2,4,12,4,0,16,true,inflate);
        return root;
    }
    static void base(Part root,String name,double x,double y,double z,double a,double b,double c,double w,double h,double d,int u,int v,boolean mirror,double inflate){root.children.put(name,new Part(name,new double[]{x,y,z,0,0,0},List.of(new Cube(new double[]{a,b,c,w,h,d},u,v,mirror,inflate))));}
    Layer decode(double inflate)throws IOException{
        try{
            Object[] locals=new Object[localCount];locals[0]=new Deform(inflate);ArrayList<Object> stack=new ArrayList<>();var in=new DataInputStream(new ByteArrayInputStream(code));
            while(in.available()>0){int op=in.readUnsignedByte();switch(op){
                case 2,3,4,5,6,7,8->stack.add(op-3);case 11,12,13->stack.add((float)(op-11));
                case 16->stack.add((int)in.readByte());case 17->stack.add((int)in.readShort());case 18->stack.add(constant(in.readUnsignedByte()));case 19->stack.add(constant(in.readUnsignedShort()));
                case 25->stack.add(locals[in.readUnsignedByte()]);case 42,43,44,45->stack.add(locals[op-42]);case 58->locals[in.readUnsignedByte()]=pop(stack);case 75,76,77,78->locals[op-75]=pop(stack);
                case 87->pop(stack);case 89->stack.add(stack.get(stack.size()-1));
                case 187->{String c=str(ref(in.readUnsignedShort(),7).a);if(!c.equals("net/minecraft/client/model/geom/builders/CubeDeformation"))throw new IOException("Unsupported allocation");stack.add(new Deform(0));}
                case 182,183,184->{Ref r=ref(in.readUnsignedShort(),10);String owner=str(ref(r.a,7).a);Ref nt=ref(r.b,12);String name=str(nt.a),desc=str(nt.b);String prefix="net/minecraft/client/model/";if(!owner.startsWith(prefix))throw new IOException("Unsupported method owner");owner=owner.substring(prefix.length());
                    int count=0;for(int i=1;desc.charAt(i)!=')';i++){char c=desc.charAt(i);if(c=='L'){i=desc.indexOf(';',i);if(i<0)throw new IOException("Descriptor");}else if(c!='F'&&c!='I'&&c!='Z')throw new IOException("Unsupported descriptor");count++;}Object[] a=new Object[count];for(int i=count-1;i>=0;i--)a[i]=pop(stack);Object self=op==184?null:pop(stack);Object result=invoke(owner,name,desc,self,a);if(!desc.endsWith("V"))stack.add(result);
                }
                case 176->{if(in.available()!=0||stack.size()!=1||!(pop(stack) instanceof Layer layer))throw new IOException("Bad layer return");return layer;}
                default->throw new IOException("Unsupported model instruction "+op);
            }if(stack.size()>512)throw new IOException("Stack limit");}
            throw new IOException("No layer return");
        }catch(RuntimeException e){throw new IOException("Invalid static layer",e);}
    }
    static Object pop(List<Object> a){return a.remove(a.size()-1);}
    static Object invoke(String owner,String name,String desc,Object self,Object[] a)throws IOException{
        String b="geom/builders/";
        if(owner.equals("HumanoidModel")&&name.equals("createMesh")&&a.length==2)return humanoid(((Deform)a[0]).value);
        if(owner.equals(b+"CubeDeformation")&&name.equals("<init>")&&a.length==1){((Deform)self).value=num(a[0]);return null;}
        if(owner.equals(b+"MeshDefinition")&&name.equals("getRoot")&&a.length==0)return self;
        if(owner.equals(b+"PartDefinition")&&name.equals("getChild")&&a.length==1){Part p=((Part)self).children.get(a[0]);if(p==null)throw new IOException("Missing model child");return p;}
        if(owner.equals(b+"CubeListBuilder")){
            if(name.equals("create")&&a.length==0)return new Builder();Builder p=(Builder)self;
            if(name.equals("texOffs")&&a.length==2){p.u=(int)num(a[0]);p.v=(int)num(a[1]);return p;}
            if(name.equals("mirror")&&a.length<=1){p.mirror=a.length==0||num(a[0])!=0;return p;}
            if(name.equals("addBox")&&a.length==7&&a[6] instanceof Deform d){p.cubes.add(new Cube(vals(a,6),p.u,p.v,p.mirror,d.value));return p;}
        }
        if(owner.equals("geom/PartPose")&&((name.equals("offset")&&a.length==3)||(name.equals("offsetAndRotation")&&a.length==6)))return Arrays.copyOf(vals(a,a.length),6);
        if(owner.equals(b+"PartDefinition")&&name.equals("addOrReplaceChild")&&a.length==3){Part p=(Part)self;Part child=new Part((String)a[0],(double[])a[2],List.copyOf(((Builder)a[1]).cubes));Part old=p.children.put(child.name,child);if(old!=null)child.children.putAll(old.children);return child;}
        if(owner.equals(b+"LayerDefinition")&&name.equals("create")&&a.length==3){int w=(int)num(a[1]),h=(int)num(a[2]);if(w<1||h<1||w>2048||h>2048)throw new IOException("Layer size");return new Layer((Part)a[0],w,h);}
        throw new IOException("Unsupported builder call "+owner+"."+name+desc);
    }
}
