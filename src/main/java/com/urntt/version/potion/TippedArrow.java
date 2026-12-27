package com.urntt.version.potion;

import net.minecraft.entity.EntityLivingBase;

/** An arrow that may be tipped. */
public interface TippedArrow extends CarriesPotion {
	/** Gives {@code victim}, whom the arrow hurt, the effects of its potion, if there are tipped arrows in this world. */
	void version$affect(EntityLivingBase victim);
}
