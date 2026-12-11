package moddedassets;

import se.llbit.chunky.Plugin;
import se.llbit.chunky.PersistentSettings;
import se.llbit.chunky.main.Chunky;
import se.llbit.log.Log;
import java.nio.file.*;

public final class ModdedAssets implements Plugin {
    @Override public void attach(Chunky chunky) {
        try {
            Path home=PersistentSettings.settingsDirectory().toPath();
            Path dir=Path.of(System.getProperty("chunky.moddedAssets",home.resolve("modded-assets").toString()));
            Files.createDirectories(dir);
            var provider=new Assets(dir,Boolean.getBoolean("chunky.moddedAssets.hideUnsupported"));
            chunky.registerBlockProvider(provider);
            var geo=new GeoArmor(provider,dir);geo.register();
            if(Boolean.getBoolean("chunky.moddedAssets.mobs"))try{MobScene.install(chunky,new MobAssets(geo));}catch(Exception e){Log.warn("Chunky Modded Assets: static mob hook unavailable",e);}
            Log.info("Chunky Modded Assets: select MODDED_ASSETS BVH implementation to enable experimental armour");
            Log.info("Chunky Modded Assets: indexed "+provider.getSupportedBlocks().size()+" block IDs from "+dir+"; reload scene/chunks to apply");
        } catch(Exception e) { Log.warn("Chunky Modded Assets: cannot load assets",e); }
    }
}
