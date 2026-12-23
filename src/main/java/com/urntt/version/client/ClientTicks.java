package com.urntt.version.client;

import com.urntt.version.mixin.client.item.TimerAccessor;
import com.urntt.version.tick.TickRate;
import com.urntt.version.tick.Ticks;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;

/** Lets the client's world follow the {@link TickRate} the server told. */
final class ClientTicks {
	/** What the game's timer was last set to, so that other mods can use it as long as the server's worlds move as always. */
	private static float speed = 1.0F;

	private ClientTicks() {
	}

	static void onTickStart(final Minecraft minecraft) {
		TickRate ticks = Ticks.client();
		if (!minecraft.isGamePaused()) {
			ticks.tick();
		}
		// As in 26.4.1, the client only gets slower. Players in a frozen world move at their usual speed.
		float wanted = ticks.runs() ? Math.min(ticks.rate() / TickRate.NORMAL, 1.0F) : 1.0F;
		if (wanted != speed) {
			Timer timer = ((TimerAccessor) minecraft).version$timer();
			timer.timerSpeed = wanted;
			speed = wanted;
		}
	}
}
