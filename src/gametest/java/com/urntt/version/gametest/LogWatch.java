package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;

/**
 * Looks for problems that the game only writes to its log, such as exceptions in what a packet does, OpenGL errors, and
 * missing sounds, so that they fail the test in which they happen. Other people's problems, of which 1.8.9 has many, do
 * not count: the mod has to be the one that complains, or be named in the message, or run when the exception is thrown.
 */
final class LogWatch extends AbstractAppender {
	private static final Pattern NAMED = Pattern.compile("\\b" + VersionMod.MOD_ID + ":[a-z]|com\\.urntt\\.");
	/** Nobody knows who has caused these. Without the mods, the game has none. */
	private static final Pattern ANYONES = Pattern.compile("^(#+ GL ERROR|Using missing texture)");
	private static final String CODE = VersionMod.class.getPackage().getName() + ".";
	private static final String TEST_CODE = LogWatch.class.getPackage().getName() + ".";
	/** What Mixin puts into the names of the methods that it adds to the game's classes. */
	private static final String ADDED_CODE = VersionMod.MOD_ID + "$";
	private static final LogWatch INSTANCE = new LogWatch();

	/** Guarded by this, as are the expected ones. */
	private final List<String> problems = new ArrayList<>();
	/** The problems that a test causes on purpose, and whether they have happened. */
	private final Map<Pattern, Boolean> expected = new LinkedHashMap<>();

	private LogWatch() {
		super("version game tests", null, null);
	}

	/** Has to run before anything that should be watched. */
	static void begin() {
		INSTANCE.start();
		((Logger) LogManager.getRootLogger()).addAppender(INSTANCE);
		Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, thrown) -> {
			INSTANCE.look("Uncaught in " + thread.getName(), thrown, false);
			if (before != null) {
				before.uncaughtException(thread, thrown);
			} else {
				ClientGameTestContext.LOGGER.error("Uncaught in {}", thread.getName(), thrown);
			}
		});
	}

	/** Says that the running test makes the mod log something in which {@code regex} is found. */
	static void expect(final String regex) {
		synchronized (INSTANCE) {
			INSTANCE.expected.put(Pattern.compile(regex), false);
		}
	}

	/** Fails if there has been a problem since the last call, or if an expected one has not happened. */
	static void checkProblems() {
		List<String> problems;
		List<Pattern> missed = new ArrayList<>();
		synchronized (INSTANCE) {
			problems = new ArrayList<>(INSTANCE.problems);
			INSTANCE.expected.forEach((pattern, happened) -> {
				if (!happened) {
					missed.add(pattern);
				}
			});
			INSTANCE.problems.clear();
			INSTANCE.expected.clear();
		}
		check(problems.isEmpty(), "the log should have no problems of the mod: " + problems);
		check(missed.isEmpty(), "the log should have " + missed);
	}

	@Override
	public void append(final LogEvent event) {
		Level level = event.getLevel();
		if (level != Level.WARN && level != Level.ERROR && level != Level.FATAL
				|| event.getLoggerName().equals(ClientGameTestContext.LOGGER.getName())) {
			return;
		}
		this.look(event.getMessage().getFormattedMessage(), event.getThrown(), event.getLoggerName().equals(VersionMod.MOD_ID));
	}

	private synchronized void look(final String message, final Throwable thrown, final boolean isOwn) {
		if (!isOwn && !NAMED.matcher(message).find() && !ANYONES.matcher(message).find() && !isRunning(thrown)) {
			return;
		}
		String problem = thrown == null ? message : message + " (" + root(thrown) + ")";
		boolean isExpected = false;
		for (Map.Entry<Pattern, Boolean> entry : this.expected.entrySet()) {
			if (entry.getKey().matcher(problem).find()) {
				entry.setValue(true);
				isExpected = true;
			}
		}
		if (!isExpected) {
			this.problems.add(problem);
		}
	}

	/** Whether the mod's code runs where {@code thrown} or one of its causes was thrown. */
	private static boolean isRunning(final Throwable thrown) {
		for (Throwable cause = thrown; cause != null; cause = cause.getCause()) {
			for (StackTraceElement element : cause.getStackTrace()) {
				boolean isTest = element.getClassName().startsWith(TEST_CODE);
				if (!isTest && (element.getClassName().startsWith(CODE) || element.getMethodName().contains(ADDED_CODE))) {
					return true;
				}
			}
		}
		return false;
	}

	private static String root(final Throwable thrown) {
		Throwable root = thrown;
		while (root.getCause() != null) {
			root = root.getCause();
		}
		StackTraceElement[] trace = root.getStackTrace();
		return trace.length == 0 ? root.toString() : root + " at " + trace[0];
	}
}
