package com.urntt.version.client.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.urntt.version.advancement.Frame;
import com.urntt.version.advancement.Samples;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ToastsTest {
	private long time = 1000L;
	private final List<String> sounds = new ArrayList<>();
	private final Toasts toasts = new Toasts(() -> this.time, this.sounds::add);

	@Test
	void aMessageSlidesInStaysAndSlidesOut() {
		this.toasts.add(Samples.shown("one", null, Frame.TASK, 2));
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
			this.toasts.add(Samples.shown("number" + number, null, number == 3 ? Frame.CHALLENGE : Frame.GOAL, 2));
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
		this.toasts.add(Samples.shown("one", null, Frame.TASK, 2));
		this.toasts.update();
		this.toasts.add(Samples.shown("two", null, Frame.TASK, 2));
		this.toasts.reset();
		this.toasts.update();
		assertEquals("", this.names());
	}

	private void pass(final long milliseconds) {
		this.time += milliseconds;
		this.toasts.update();
	}

	private String names() {
		StringBuilder names = new StringBuilder();
		this.toasts.visible().forEach(shown -> names.append(' ').append(shown.id.getResourcePath()));
		return names.toString().trim();
	}
}
