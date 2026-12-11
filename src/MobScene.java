package moddedassets;

import se.llbit.chunky.entity.Entity;
import se.llbit.chunky.main.Chunky;
import se.llbit.chunky.renderer.scene.*;
import se.llbit.chunky.world.*;
import se.llbit.chunky.world.region.MCRegion;
import se.llbit.json.*;
import se.llbit.log.Log;
import se.llbit.nbt.Tag;
import se.llbit.util.TaskTracker;
import java.lang.reflect.Field;
import java.util.*;

/** Opt-in snapshot-495 scene integration. Native scene entity collection is read-only;
 * replace only its private world-entity list with a copied list, never alter actors. */
final class MobScene extends Scene {
    static final String KEY="modded-assets:static-mobs-v1";
    static final int LIMIT=10000;
    static final class Access {
        final Field sceneEntities,worldEntities;
        Access()throws ReflectiveOperationException {
            sceneEntities=Scene.class.getDeclaredField("entities");worldEntities=SceneEntities.class.getDeclaredField("entities");
            if(sceneEntities.getType()!=SceneEntities.class||worldEntities.getType()!=ArrayList.class||!sceneEntities.trySetAccessible()||!worldEntities.trySetAccessible())throw new IllegalAccessException("Unexpected scene entity layout");
        }
        SceneEntities manager(Scene s)throws IllegalAccessException{return (SceneEntities)sceneEntities.get(s);}
        void replace(Scene s,Collection<? extends Entity> entries)throws IllegalAccessException {worldEntities.set(manager(s),new ArrayList<>(entries));}
    }
    final MobAssets mobs; final Access access;
    MobScene(MobAssets m,Access a){super();mobs=m;access=a;}
    MobScene(Scene source,MobAssets m,Access a){super(source);mobs=m;access=a;}
    static void install(Chunky chunky,MobAssets mobs)throws ReflectiveOperationException {
        if(chunky.sceneInitialized()||chunky.getSceneFactory()!=SceneFactory.DEFAULT){Log.warn("Modded Assets mob import disabled: another scene factory is active or scene already initialized");return;}
        Access a=new Access();chunky.setSceneFactory(new SceneFactory(){public Scene newScene(){return new MobScene(mobs,a);}public Scene copyScene(Scene s){return new MobScene(s,mobs,a);}});
        Log.info("Modded Assets: experimental static mob scene factory enabled ("+MobAssets.BINDINGS.size()+" supported species)");
    }
    List<Entity> nativeEntities(){List<Entity> l=new ArrayList<>();for(Entity e:getEntities())if(!(e instanceof MobAssets.Mob))l.add(e);return l;}
    void replaceMobs(List<MobAssets.Spec> specs)throws IllegalAccessException {List<Entity> l=nativeEntities();int n=0;for(var s:specs)try{mobs.layer(s.id());l.add(mobs.new Mob(s));n++;}catch(Exception e){mobs.warn(s.id(),e);}access.replace(this,l);Log.info("Modded Assets: imported "+n+" static mobs");}
    @Override public synchronized JsonObject toJson(){JsonObject j=super.toJson();JsonObject additional=j.get("additionalData").object().copy();additional.set(KEY,MobAssets.saveSpecs(getEntities()));j.set("additionalData",additional);return j;}
    @Override public synchronized void fromJson(JsonObject j){super.fromJson(j);try{replaceMobs(MobAssets.readSaved(j.get("additionalData").object().get(KEY)));}catch(Exception e){Log.warn("Modded Assets: cannot restore static mobs",e);}}
    @Override public synchronized void loadChunks(TaskTracker tracker,World world,Map<RegionPosition,List<ChunkPosition>> selection){
        if(world==null||selection.isEmpty()){super.loadChunks(tracker,world,selection);return;}
        // Native copyState shares its entity list; detach before native load clears it.
        try{access.replace(this,nativeEntities());}catch(Exception e){Log.warn("Modded Assets: unable to isolate entity list; using native load",e);super.loadChunks(tracker,world,selection);return;}
        super.loadChunks(tracker,world,selection);
        try {
            Dimension dim=world.currentDimension();Set<String> seen=new HashSet<>();List<MobAssets.Spec> found=new ArrayList<>();int failed=0;
            int count=0;
            try(var scan=tracker.task("Scanning static mob entity chunks")){
            for(ChunkPosition cp:getChunks()){
                scan.update(getChunks().size(),++count);
                if(found.size()>=LIMIT||Thread.currentThread().isInterrupted())break;
                try {var region=dim.getRegion(cp.getRegionPosition());if(!(region instanceof MCRegion mc))continue;
                    Map<String,Tag> tags=mc.getEntityTags(cp,MobAssets.entityTagNames());if(tags==null)continue;Tag list=tags.get(".Entities");if(list==null||!list.isList())continue;
                    for(Tag t:list.asList()){var s=MobAssets.fromNbt(t,cp.x,cp.z,getYClipMin(),getYClipMax());if(s!=null&&seen.add(s.key()))found.add(s);if(found.size()>=LIMIT)break;}
                }catch(Exception e){failed++;if(failed==1)Log.warn("Modded Assets: entity region read failed at "+cp,e);}
            }
            }
            if(failed>0)Log.warn("Modded Assets: "+failed+" entity chunks could not be read");
            if(Thread.currentThread().isInterrupted())return;
            replaceMobs(found);if(!found.isEmpty()){try(var task=tracker.task("Building static mob BVH")){access.manager(this).buildBvh(task,origin);}refresh();}
        }catch(Exception e){Log.warn("Modded Assets: static mob import failed; native scene retained",e);try{access.replace(this,nativeEntities());access.manager(this).buildBvh(TaskTracker.Task.NONE,origin);}catch(Exception fallback){Log.warn("Modded Assets: native BVH recovery failed",fallback);}}
    }
}
