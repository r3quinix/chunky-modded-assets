package moddedassets;

import java.io.*;
import java.util.*;

/** Strict interpreter of supported straight-line Citadel model constructors.
 * All objects are inert host-side data. No Minecraft/mod classes are loaded or invoked. */
final class CitadelModel {
    static final String PREFIX="com/github/alexthe666/alexsmobs/";
    static final String CITADEL=PREFIX+"citadel/client/model/";
    static final Object SELF=new Object(), ANIMATOR=new Object();
    static final class Part {
        String name; int u,v; double[] pose=new double[6];
        final List<StaticLayer.Cube> cubes=new ArrayList<>(); final List<Part> children=new ArrayList<>();
        Part parent;
    }
    static StaticLayer.Layer decode(byte[] bytes,String model)throws IOException {
        StaticLayer data=new StaticLayer(bytes,"<init>",true);
        String own=PREFIX+"client/model/"+model;
        Map<String,Object> fields=new HashMap<>(); List<Part> parts=new ArrayList<>();
        List<Object> stack=new ArrayList<>(); int tw=0,th=0;
        try(var in=new DataInputStream(new ByteArrayInputStream(data.code))){
            while(in.available()>0){int op=in.readUnsignedByte();switch(op){
                case 2,3,4,5,6,7,8->stack.add(op-3);case 11,12,13->stack.add((float)(op-11));
                case 16->stack.add((int)in.readByte());case 17->stack.add((int)in.readShort());case 18->stack.add(data.constant(in.readUnsignedByte()));case 19->stack.add(data.constant(in.readUnsignedShort()));
                case 42->stack.add(SELF);case 89->stack.add(stack.get(stack.size()-1));
                case 187->{String c=data.str(data.ref(in.readUnsignedShort(),7).a());if(!c.equals(CITADEL+"AdvancedModelBox")||parts.size()>=128)throw new IOException("Unsupported allocation");Part p=new Part();parts.add(p);stack.add(p);}
                case 180,181->{var ref=data.ref(in.readUnsignedShort(),9);String owner=data.str(data.ref(ref.a(),7).a());var nt=data.ref(ref.b(),12);String name=data.str(nt.a()),desc=data.str(nt.b());if(!owner.equals(own))throw new IOException("Unexpected field owner "+owner);
                    if(op==180){if(StaticLayer.pop(stack)!=SELF||!desc.equals("L"+CITADEL+"AdvancedModelBox;")||!(fields.get(name) instanceof Part p))throw new IOException("Unsupported field read");stack.add(p);}
                    else{Object v=StaticLayer.pop(stack);if(StaticLayer.pop(stack)!=SELF)throw new IOException("Field receiver");
                        if(desc.equals("I")&&name.equals("texWidth"))tw=(int)StaticLayer.num(v);
                        else if(desc.equals("I")&&name.equals("texHeight"))th=(int)StaticLayer.num(v);
                        else if(desc.equals("L"+CITADEL+"AdvancedModelBox;")&&v instanceof Part p){if(p.name==null)throw new IOException("Uninitialised part");fields.put(name,p);}
                        else if(name.equals("animator")&&desc.equals("L"+CITADEL+"ModelAnimator;")&&v==ANIMATOR){}else throw new IOException("Unsupported field write "+name);
                    }}
                case 182,183,184->{var ref=data.ref(in.readUnsignedShort(),10);String owner=data.str(data.ref(ref.a(),7).a());var nt=data.ref(ref.b(),12);String name=data.str(nt.a()),desc=data.str(nt.b());
                    int count=0;for(int i=1;desc.charAt(i)!=')';i++){char c=desc.charAt(i);if(c=='L'){i=desc.indexOf(';',i);if(i<0)throw new IOException("Bad descriptor");}else if(c!='F'&&c!='I'&&c!='Z')throw new IOException("Unsupported argument");count++;}
                    Object[] a=new Object[count];for(int i=count-1;i>=0;i--)a[i]=StaticLayer.pop(stack);Object self=op==184?null:StaticLayer.pop(stack);
                    if(owner.equals(CITADEL+"AdvancedEntityModel")&&name.equals("<init>")&&desc.equals("()V")&&self==SELF&&op==183){}
                    else if(owner.equals(own)&&name.equals("updateDefaultPose")&&desc.equals("()V")&&self==SELF&&op==182){}
                    else if(owner.equals(own)&&self==SELF&&op==182&&(name.equals("setRotationAngle")||name.equals("setRotateAngle"))&&desc.equals("(L"+CITADEL+"AdvancedModelBox;FFF)V")&&a[0] instanceof Part p){for(int i=0;i<3;i++){double angle=StaticLayer.num(a[i+1]);if(!Double.isFinite(angle)||Math.abs(angle)>32)throw new IOException("Invalid static rotation");p.pose[i+3]=angle;}}
                    else if(owner.equals(CITADEL+"ModelAnimator")&&name.equals("create")&&desc.equals("()L"+CITADEL+"ModelAnimator;")&&op==184){stack.add(ANIMATOR);}
                    else if(owner.equals(CITADEL+"AdvancedModelBox")&&self instanceof Part p){
                        if(name.equals("<init>")&&desc.equals("(L"+CITADEL+"AdvancedEntityModel;Ljava/lang/String;)V")&&op==183&&a[0]==SELF&&a[1] instanceof String n){p.name=n;}
                        else if((name.equals("setPos")||name.equals("setRotationPoint"))&&desc.equals("(FFF)V")){System.arraycopy(StaticLayer.vals(a,3),0,p.pose,0,3);}
                        else if(name.equals("setTextureOffset")&&desc.equals("(II)L"+CITADEL+"AdvancedModelBox;")){p.u=(int)StaticLayer.num(a[0]);p.v=(int)StaticLayer.num(a[1]);stack.add(p);}
                        else if(name.equals("addChild")&&desc.equals("(L"+CITADEL+"basic/BasicModelPart;)V")&&a[0] instanceof Part child&&child.parent==null&&child!=p){for(Part q=p;q!=null;q=q.parent)if(q==child)throw new IOException("Cyclic model");p.children.add(child);child.parent=p;}
                        else if(name.equals("addBox")&&desc.equals("(FFFFFFFZ)V")&&p.cubes.size()<128){double[] b=StaticLayer.vals(a,7);p.cubes.add(new StaticLayer.Cube(Arrays.copyOf(b,6),p.u,p.v,StaticLayer.num(a[7])!=0,b[6]));}
                        else throw new IOException("Unsupported Citadel call "+name+desc);
                    }else throw new IOException("Unsupported method "+owner+"."+name+desc);
                }
                case 177->{if(in.available()!=0||!stack.isEmpty()||tw<1||th<1||tw>2048||th>2048)throw new IOException("Invalid constructor return");List<Part> roots=parts.stream().filter(p->p.parent==null).toList();if(roots.size()!=1||!("root".equals(roots.get(0).name)||"body".equals(roots.get(0).name)))throw new IOException("Expected one root");return new StaticLayer.Layer(convert(roots.get(0),0),tw,th);}
                default->throw new IOException("Unsupported Citadel instruction "+op);
            }if(stack.size()>512)throw new IOException("Stack limit");}
        }catch(RuntimeException e){throw new IOException("Malformed Citadel model",e);}throw new IOException("No constructor return");
    }
    static StaticLayer.Part convert(Part p,int depth)throws IOException{if(depth>32||p.name==null)throw new IOException("Invalid model hierarchy");var q=new StaticLayer.Part(p.name,p.pose.clone(),List.copyOf(p.cubes));for(Part child:p.children)if(q.children.put(child.name,convert(child,depth+1))!=null)throw new IOException("Duplicate child name");return q;}
}
