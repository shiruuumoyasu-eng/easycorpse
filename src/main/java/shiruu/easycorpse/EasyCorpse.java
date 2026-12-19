package shiruu.easycorpse;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

import shiruu.easycorpse.command.CorpseCommands;
import shiruu.easycorpse.corpse.CorpseTeleports;
import shiruu.easycorpse.data.CorpseIndex;
import shiruu.easycorpse.network.SkinPackets;
import shiruu.easycorpse.registries.EditorMenus;
import shiruu.easycorpse.skin.SkinService;

@Mod(EasyCorpse.MOD_ID)
public final class EasyCorpse {
    public static final String MOD_ID = "easycorpse";

    public EasyCorpse(IEventBus modBus) {
        EditorMenus.register(modBus);
        NeoForge.EVENT_BUS.addListener(CorpseCommands::register);
        NeoForge.EVENT_BUS.addListener(SkinService::tracking);
        NeoForge.EVENT_BUS.addListener(CorpseIndex::joined);
        NeoForge.EVENT_BUS.addListener(CorpseIndex::left);
        NeoForge.EVENT_BUS.addListener(CorpseTeleports::tick);
        NeoForge.EVENT_BUS.addListener(CorpseTeleports::stopped);
        modBus.addListener(SkinPackets::register);
    }
}
