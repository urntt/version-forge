package com.urntt.version.mixin.combat;

import java.util.List;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.NetworkSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Which players joined before which. */
@Mixin(NetworkSystem.class)
public interface NetworkSystemAccessor {
	@Accessor("networkManagers")
	List<NetworkManager> version$connections();
}
