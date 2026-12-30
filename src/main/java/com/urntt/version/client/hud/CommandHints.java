package com.urntt.version.client.hud;

import com.urntt.version.feature.Features;
import com.urntt.version.mixin.client.hud.TextFieldAccessor;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import org.lwjgl.input.Keyboard;

/**
 * {@link Features#COMMAND_HINTS}: the list of 26.4.1 ({@code CommandSuggestions}) with what the last word of a command can be.
 * There, the client knows the server's commands. Here, only the server does, so it is asked when the player stops typing.
 * Until it answers, what it has told before about the same word is shown.
 */
public final class CommandHints {
	/** How long the player has to stop typing before the server is asked, and how long an answer may take, in ticks. */
	private static final int PAUSE = 4;
	private static final int PATIENCE = 60;

	private static final int MOST_LINES = 10;
	private static final int LINE_HEIGHT = 12;
	/** How far above the bottom of the screen the list ends. */
	private static final int BOTTOM = 15;
	private static final int BACKGROUND = 0xD0000000;
	private static final int DOTS = 0xFFFFFFFF;
	private static final int SELECTED = 0xFFFFFF00;
	private static final int OTHERS = 0xFFAAAAAA;
	private static final int REST = 0xFF808080;
	private static final String COMMAND = "/";
	private static final String NAMESPACE = "minecraft:";

	private final GuiTextField field;
	private final FontRenderer font;
	private final int screenHeight;
	/** Asks the server how a text can go on, which {@link #onAnswer} hears. */
	private final Consumer<String> server;

	private String text;
	/** Whether the list opens by itself, which it does as soon as the player writes something. */
	private boolean opensItself;
	private boolean isAnswerWanted;
	private int ticksSinceEdit;

	/** What the server has been asked and has not answered, or null. */
	private String question;
	private int ticksSinceQuestion;
	/** What it was asked before that, and its answer. */
	private String answered = "";
	private String[] answer = {};

	/** What is shown, or null. */
	private Hints hints;

	public CommandHints(final GuiTextField field, final FontRenderer font, final int screenHeight, final Consumer<String> server) {
		this.field = field;
		this.font = font;
		this.screenHeight = screenHeight;
		this.server = server;
		this.text = field.getText();
	}

	/** Called in every tick. */
	public void tick() {
		this.ticksSinceEdit++;
		this.ticksSinceQuestion++;
		if (this.isAnswerWanted && this.ticksSinceEdit >= PAUSE) {
			this.ask();
		}
	}

	private void ask() {
		if (this.question != null && this.ticksSinceQuestion < PATIENCE) {
			return;
		}
		String start = this.start();
		if (!start.isEmpty()) {
			this.isAnswerWanted = false;
			this.question = start;
			this.ticksSinceQuestion = 0;
			this.server.accept(start);
		}
	}

	/** Called when the server tells how the text it was asked about can go on. */
	public void onAnswer(final String[] words) {
		if (this.question != null) {
			this.answered = this.question;
			this.question = null;
			this.answer = words;
			if (this.opensItself && this.hints == null) {
				this.show();
			}
		}
	}

	/**
	 * Called when the text may be another one, after a key or with none after a click in the chat. The arrow keys also bring back
	 * older messages, which need no list.
	 */
	public void onTyped(final int key) {
		if (this.field.getText().equals(this.text)) {
			return;
		}
		this.text = this.field.getText();
		this.hints = null;
		this.opensItself = this.text.startsWith(COMMAND) && key != Keyboard.KEY_UP && key != Keyboard.KEY_DOWN;
		this.isAnswerWanted = this.opensItself;
		this.ticksSinceEdit = 0;
		if (this.opensItself) {
			this.show();
		}
	}

	/** Answers with whether {@code key} was for the list. */
	public boolean onKey(final int key) {
		if (this.hints != null && this.hints.onKey(key)) {
			return true;
		}
		if (key != Keyboard.KEY_TAB) {
			return false;
		}
		// Also for the names of players in a message.
		this.opensItself = true;
		this.show();
		if (this.hints == null) {
			this.ask();
		}
		return true;
	}

	/** Answers with whether the click was on the list. */
	public boolean onClick(final int x, final int y) {
		return this.hints != null && this.hints.onClick(x, y);
	}

	/** Answers with whether the mouse is over the list. */
	public boolean onWheel(final int x, final int y, final int lines) {
		return this.hints != null && this.hints.onWheel(x, y, lines);
	}

	public void draw(final int mouseX, final int mouseY) {
		if (this.hints != null) {
			this.hints.draw(mouseX, mouseY);
		}
	}

	/** The text up to the cursor. */
	private String start() {
		return this.text.substring(0, Math.min(this.field.getCursorPosition(), this.text.length()));
	}

	private static int lastWord(final String start) {
		return start.lastIndexOf(' ') + 1;
	}

	/** Shows what fits of the last answer, if it is about the same word. */
	private void show() {
		String start = this.start();
		int word = lastWord(start);
		if (this.answered.isEmpty() || !start.startsWith(this.answered) || lastWord(this.answered) != word) {
			return;
		}
		// 26.4.1 leaves out the slash.
		int from = word == 0 && start.startsWith(COMMAND) ? COMMAND.length() : word;
		String typed = start.substring(from);
		List<String> words = Arrays.stream(this.answer).map(EnumChatFormatting::getTextWithoutFormattingCodes)
				.map(option -> from == word || !option.startsWith(COMMAND) ? option : option.substring(from))
				.filter(option -> !option.isEmpty() && !option.equals(typed) && matches(option, typed)).distinct()
				.sorted(String.CASE_INSENSITIVE_ORDER).collect(Collectors.toList());
		this.hints = words.isEmpty() ? null : new Hints(words, from, start.length());
		if (this.hints != null) {
			this.hints.select(0);
		}
	}

	private static boolean matches(final String option, final String typed) {
		String lower = option.toLowerCase(Locale.ROOT);
		String wanted = typed.toLowerCase(Locale.ROOT);
		return lower.startsWith(wanted) || lower.startsWith(NAMESPACE + wanted);
	}

	/** The list while it is open. */
	private final class Hints {
		private final List<String> words;
		/** Which part of the text a word replaces. */
		private final int from;
		private final int to;
		private final String original;
		private final int x;
		private final int y;
		private final int width;
		private final int height;
		private int first;
		private int current;
		private int lastMouseX = -1;
		private int lastMouseY = -1;
		/** Whether the tab key goes on to the next word, because it has used one already. */
		private boolean tabCycles;

		private Hints(final List<String> words, final int from, final int to) {
			this.words = words;
			this.from = from;
			this.to = to;
			this.original = CommandHints.this.text;
			int widest = words.stream().mapToInt(CommandHints.this.font::getStringWidth).max().getAsInt();
			int left = CommandHints.this.field.xPosition;
			this.x = MathHelper.clamp_int(left + CommandHints.this.font.getStringWidth(this.original.substring(0, from)), 0,
					Math.max(left + CommandHints.this.field.getWidth() - widest, 0)) - 1;
			this.width = widest + 1;
			this.height = Math.min(words.size(), MOST_LINES) * LINE_HEIGHT;
			this.y = CommandHints.this.screenHeight - BOTTOM - this.height;
		}

		private int lastFirst() {
			return Math.max(this.words.size() - MOST_LINES, 0);
		}

		private void select(final int index) {
			this.current = Math.floorMod(index, this.words.size());
		}

		private void cycle(final int step) {
			this.select(this.current + step);
			if (this.current < this.first) {
				this.first = MathHelper.clamp_int(this.current, 0, this.lastFirst());
			} else if (this.current >= this.first + MOST_LINES) {
				this.first = MathHelper.clamp_int(this.current + 1 - MOST_LINES, 0, this.lastFirst());
			}
		}

		private String with(final String word) {
			return this.original.substring(0, this.from) + word + this.original.substring(this.to);
		}

		private void use() {
			CommandHints.this.field.setText(this.with(this.words.get(this.current)));
			CommandHints.this.field.setCursorPosition(this.from + this.words.get(this.current).length());
			CommandHints.this.text = CommandHints.this.field.getText();
			this.tabCycles = true;
		}

		private boolean onKey(final int key) {
			switch (key) {
				case Keyboard.KEY_UP:
				case Keyboard.KEY_DOWN:
					this.cycle(key == Keyboard.KEY_UP ? -1 : 1);
					this.tabCycles = false;
					return true;
				case Keyboard.KEY_TAB:
					if (this.tabCycles) {
						this.cycle(GuiScreen.isShiftKeyDown() ? -1 : 1);
					}
					this.use();
					return true;
				case Keyboard.KEY_ESCAPE:
					CommandHints.this.hints = null;
					CommandHints.this.opensItself = false;
					return true;
				default:
					return false;
			}
		}

		private boolean isOver(final int mouseX, final int mouseY) {
			return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
		}

		private boolean onClick(final int mouseX, final int mouseY) {
			if (!this.isOver(mouseX, mouseY)) {
				return false;
			}
			this.select((mouseY - this.y) / LINE_HEIGHT + this.first);
			this.use();
			return true;
		}

		private boolean onWheel(final int mouseX, final int mouseY, final int lines) {
			if (!this.isOver(mouseX, mouseY)) {
				return false;
			}
			this.first = MathHelper.clamp_int(this.first - lines, 0, this.lastFirst());
			return true;
		}

		private void draw(final int mouseX, final int mouseY) {
			boolean mouseMoved = this.lastMouseX != mouseX || this.lastMouseY != mouseY;
			this.lastMouseX = mouseX;
			this.lastMouseY = mouseY;
			int bottom = this.y + this.height;
			boolean isMoreAbove = this.first > 0;
			boolean isMoreBelow = this.first < this.lastFirst();
			if (isMoreAbove || isMoreBelow) {
				Gui.drawRect(this.x, this.y - 1, this.x + this.width, this.y, BACKGROUND);
				Gui.drawRect(this.x, bottom, this.x + this.width, bottom + 1, BACKGROUND);
				for (int dot = this.x; dot < this.x + this.width; dot += 2) {
					if (isMoreAbove) {
						Gui.drawRect(dot, this.y - 1, dot + 1, this.y, DOTS);
					}
					if (isMoreBelow) {
						Gui.drawRect(dot, bottom, dot + 1, bottom + 1, DOTS);
					}
				}
			}
			for (int line = 0; line * LINE_HEIGHT < this.height; line++) {
				int top = this.y + line * LINE_HEIGHT;
				int index = this.first + line;
				Gui.drawRect(this.x, top, this.x + this.width, top + LINE_HEIGHT, BACKGROUND);
				if (mouseMoved && mouseX > this.x && mouseX < this.x + this.width && mouseY > top && mouseY < top + LINE_HEIGHT) {
					this.select(index);
				}
				CommandHints.this.font.drawStringWithShadow(this.words.get(index), this.x + 1, top + 2, index == this.current ? SELECTED : OTHERS);
			}
			this.drawRest();
		}

		/** Writes the rest of the selected word behind the cursor. */
		private void drawRest() {
			String contents = CommandHints.this.text;
			String whole = this.with(this.words.get(this.current));
			GuiTextField input = CommandHints.this.field;
			if (!whole.startsWith(contents) || input.getCursorPosition() < contents.length() || contents.length() >= input.getMaxStringLength()) {
				return;
			}
			String visible = contents.substring(Math.min(((TextFieldAccessor) input).version$firstVisible(), contents.length()));
			if (CommandHints.this.font.getStringWidth(visible) <= input.getWidth()) {
				CommandHints.this.font.drawStringWithShadow(whole.substring(contents.length()), input.xPosition
						+ CommandHints.this.font.getStringWidth(visible), input.yPosition, REST);
			}
		}
	}
}
