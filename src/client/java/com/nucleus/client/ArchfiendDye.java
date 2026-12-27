package com.nucleus.client;

import java.util.regex.Pattern;

/** Matches the server's personal result or a multi-line dye broadcast for this player. */
final class ArchfiendDye {
	static final String DOUBLED = "jade_doubled";
	static final String DELETED = "jade_deleted";
	private static final Pattern FOUND = Pattern.compile(
		"wow!\\s+(?:\\[[^\\]\\r\\n]+\\]\\s*)*([a-z0-9_]{1,16})\\s+found a jade dye!");
	private static final String DOUBLE_RESULT =
		"miraculously, this item was doubled by their high class archfiend helmet!";
	private static final String DELETE_RESULT =
		"tragically, this item was deleted by their high class archfiend helmet!";
	private long expires;

	void reset() {
		expires = 0;
	}

	// Input is formatting-free, lower-case server text. A packet can contain
	// the entire announcement, or just one of its lines.
	String accept(String text, String own, long now) {
		if (expires == 0 && !text.contains("wow!") && !text.contains("jackpot!") && !text.contains("womp womp!")) {
			return null;
		}
		for (String raw : text.split("\\R")) {
			String line = raw.strip();
			if (line.isEmpty()) continue;
			if (line.startsWith("jackpot!") || line.startsWith("womp womp!")) {
				reset();
				if (line.equals("jackpot! you just doubled a jade dye!")) return DOUBLED;
				if (line.equals("womp womp! you just deleted a jade dye!")) return DELETED;
				continue;
			}
			if (line.startsWith("wow!")) {
				reset();
				var found = FOUND.matcher(line);
				if (!found.lookingAt() || !found.group(1).equalsIgnoreCase(own)) continue;
				expires = now + 3000L;
				line = line.substring(found.end()).strip();
				if (line.isEmpty()) continue;
			}
			if (expires == 0 || now >= expires) { reset(); continue; }
			// Some components concatenate the chance and result without a newline.
			if (line.startsWith("a ") || line.startsWith("an ")) {
				int end = line.indexOf("magic find)");
				if (end >= 0 && line.contains("chance!")) {
					line = line.substring(end + "magic find)".length()).strip();
					if (line.isEmpty()) continue;
				}
			}
			reset();
			if (line.equals(DOUBLE_RESULT)) return DOUBLED;
			if (line.equals(DELETE_RESULT)) return DELETED;
		}
		return null;
	}
}
