package com.urntt.version.client.toast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.urntt.version.advancement.Frame;
import com.urntt.version.advancement.Samples;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;

class ToastsTest {
	private long time = 1000L;
	private final List<String> sounds = new ArrayList<>();
	private final Toasts toasts = new Toasts(() -> this.time, this.sounds::add);

	@Test
	void aMessageSlidesInStaysAndSlidesOut() {
		this.toasts.add(new AdvancementToast(Samples.shown("one", null, Frame.TASK, 2)));
		assertEquals(0, this.toasts.visible().size());
		this.toasts.update();
		assertEquals(0.0F, this.toasts.visiblePart(0));
		assertEquals("[ui.toast.in]", this.sounds.toString());
		this.pass(300L);
		assertEquals(0.25F, this.toasts.visiblePart(0));
		this.pass(300L);
		assertEquals(1.0F, this.toasts.visiblePart(0));
		this.pass(4999L);
		assertEquals("[ui.toast.in]", this.sounds.toString());
		this.pass(1L);
		assertEquals("[ui.toast.in, ui.toast.out]", this.sounds.toString());
		assertEquals(1.0F, this.toasts.visiblePart(0));
		this.pass(300L);
		assertEquals(0.75F, this.toasts.visiblePart(0));
		this.pass(300L);
		assertEquals(0.0F, this.toasts.visiblePart(0));
		this.pass(1L);
		assertEquals(0, this.toasts.visible().size());
	}

	@Test
	void fiveFitOnTheScreen() {
		for (int number = 0; number < 7; number++) {
			this.toasts.add(new AdvancementToast(Samples.shown("number" + number, null, number == 3 ? Frame.CHALLENGE : Frame.GOAL, 2)));
		}
		this.toasts.update();
		assertEquals("number0 number1 number2 number3 number4", this.names());
		assertEquals("[ui.toast.in, ui.toast.challenge_complete]", this.sounds.toString());
		this.pass(5600L);
		this.pass(601L);
		assertEquals("number5 number6", this.names());
	}

	@Test
	void theyEndWithTheConnection() {
		this.toasts.add(new AdvancementToast(Samples.shown("one", null, Frame.TASK, 2)));
		this.toasts.update();
		this.toasts.add(new AdvancementToast(Samples.shown("two", null, Frame.TASK, 2)));
		this.toasts.reset();
		this.toasts.update();
		assertEquals("", this.names());
	}

	@Test
	void oneMessageTellsOfAllNewRecipes() {
		this.toasts.addRecipe(new ItemStack(new Item(), 1));
		this.toasts.addRecipe(new ItemStack(new Item(), 2));
		this.toasts.update();
		assertEquals(1, this.toasts.visible().size());
		RecipeToast recipes = (RecipeToast) this.toasts.visible().get(0);
		assertEquals(2, recipes.results().size());
		this.pass(600L);
		this.pass(4000L);
		this.toasts.addRecipe(new ItemStack(new Item(), 3));
		assertEquals(3, recipes.results().size());
		this.pass(0L);
		// It stays for five more seconds.
		this.pass(4999L);
		assertEquals("[ui.toast.in]", this.sounds.toString());
		this.pass(1L);
		assertEquals("[ui.toast.in, ui.toast.out]", this.sounds.toString());
		this.pass(601L);
		this.toasts.addRecipe(new ItemStack(new Item(), 4));
		this.toasts.update();
		assertEquals(1, ((RecipeToast) this.toasts.visible().get(0)).results().size());
	}

	@Test
	void aMessageThatIsLeavingComesBackForMore() {
		this.toasts.addRecipe(new ItemStack(new Item(), 1));
		this.toasts.update();
		this.pass(600L);
		this.pass(5000L);
		this.pass(300L);
		assertEquals(0.75F, this.toasts.visiblePart(0));
		this.toasts.addRecipe(new ItemStack(new Item(), 2));
		this.pass(0L);
		assertEquals("[ui.toast.in, ui.toast.out, ui.toast.in]", this.sounds.toString());
		this.pass(600L);
		assertEquals(1.0F, this.toasts.visiblePart(0));
		this.pass(4000L);
		assertEquals(1, this.toasts.visible().size());
		assertEquals("[ui.toast.in, ui.toast.out, ui.toast.in]", this.sounds.toString());
	}

	@Test
	void theResultsTakeTurns() {
		RecipeToast recipes = new RecipeToast();
		for (int number = 0; number < 4; number++) {
			recipes.add(new ItemStack(new Item(), 1));
		}
		assertEquals("0 0 1 2 3 0", recipes.current(0L) + " " + recipes.current(1249L) + " " + recipes.current(1250L) + " " + recipes.current(2500L)
				+ " " + recipes.current(4999L) + " " + recipes.current(5000L));
		// More than there are milliseconds.
		for (int number = 0; number < 9996; number++) {
			recipes.add(new ItemStack(new Item(), 1));
		}
		assertEquals(4999, recipes.current(4999L));
	}

	private void pass(final long milliseconds) {
		this.time += milliseconds;
		this.toasts.update();
	}

	private String names() {
		StringBuilder names = new StringBuilder();
		this.toasts.visible().forEach(toast -> names.append(' ').append(((AdvancementToast) toast).advancement().id.getResourcePath()));
		return names.toString().trim();
	}
}
