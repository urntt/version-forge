package com.urntt.version.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ServerAddressesTest {
	@ParameterizedTest(name = "''{0}'' matches ''{1}'': {2}")
	@CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
			"mc.example.com|mc.example.com|true",
			"MC.Example.com|mc.example.COM:25565|true",
			"mc.example.com|mc.example.com:25566|true",
			"mc.example.com:25565|mc.example.com|true",
			"mc.example.com:25566|mc.example.com|false",
			"mc.example.com|play.example.com|false",
			"  mc.example.com  |mc.example.com|true",
			"192.168.1.5|192.168.1.5:51234|true",
			"[::1]:25565|[::1]|true",
			"::1|[::1]:25570|true",
			"bücher.example|xn--bcher-kva.example|true",
			"localhost|localhost:41234|true",
	})
	void matches(final String entry, final String address, final boolean expected) {
		assertEquals(expected, ServerAddresses.matches(entry, address));
	}

	@ParameterizedTest
	@ValueSource(strings = {"mc.example.com:25566", "localhost", "192.168.1.5", "[::1]:25565", "bücher.example"})
	void acceptsValidEntries(final String entry) {
		assertTrue(ServerAddresses.isValid(entry));
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "   ", "mc.example.com:abc", "mc.example.com:99999", "[::1", "mc example.com",
			"not a host:port:x"})
	void rejectsInvalidEntries(final String entry) {
		assertFalse(ServerAddresses.isValid(entry));
	}
}
