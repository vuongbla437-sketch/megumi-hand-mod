package com.megumihand;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(MegumiHandMod.MODID)
public class MegumiHandMod {
    public static final String MODID = "megumihand";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MegumiHandMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
    }
}
