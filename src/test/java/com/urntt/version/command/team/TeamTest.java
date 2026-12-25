package com.urntt.version.command.team;

import static com.urntt.version.command.team.CollisionRule.ALWAYS;
import static com.urntt.version.command.team.CollisionRule.NEVER;
import static com.urntt.version.command.team.CollisionRule.PUSH_OTHER_TEAMS;
import static com.urntt.version.command.team.CollisionRule.PUSH_OWN_TEAM;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import org.junit.jupiter.api.Test;

class TeamTest {
	@Test
	void bothRulesHaveToAllowIt() {
		CollisionRule[] rules = {ALWAYS, NEVER, PUSH_OTHER_TEAMS, PUSH_OWN_TEAM};
		// For two teams, and for the same one.
		boolean[] different = {true, false, false, true};
		boolean[] same = {true, false, true, false};
		for (int one = 0; one < rules.length; one++) {
			for (int other = 0; other < rules.length; other++) {
				assertEquals(different[one] && different[other], CollisionRule.allow(rules[one], rules[other], false), rules[one] + " " + rules[other]);
				assertEquals(same[one] && same[other], CollisionRule.allow(rules[one], rules[other], true), rules[one] + " " + rules[other]);
			}
		}
	}

	@Test
	void unknownRulesPush() {
		assertEquals(NEVER, CollisionRule.find("never"));
		assertEquals(ALWAYS, CollisionRule.find("sometimes"));
	}

	@Test
	void prefixesHaveTheColorOfTheTeam() {
		IChatComponent plain = new ChatComponentText("[R] ");
		assertEquals("[R] ", TeamData.wirePrefix(EnumChatFormatting.RESET, plain));
		assertEquals("", TeamData.wireSuffix(EnumChatFormatting.RESET, null));
		assertEquals("\u00A7c[R] ", TeamData.wirePrefix(EnumChatFormatting.RED, plain));
		assertEquals("\u00A7c", TeamData.wirePrefix(EnumChatFormatting.RED, null));
		assertEquals("[R] \u00A7r", TeamData.wireSuffix(EnumChatFormatting.RED, plain));
		IChatComponent green = new ChatComponentText("G ");
		green.getChatStyle().setColor(EnumChatFormatting.GREEN);
		assertEquals("\u00A7aG \u00A7r", TeamData.wirePrefix(EnumChatFormatting.RESET, green));
		assertEquals("\u00A7c\u00A7aG \u00A7c", TeamData.wirePrefix(EnumChatFormatting.RED, green));
	}
}
