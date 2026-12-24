package com.software.dev.util;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EnvTemplateResolverTest {

    @Test
    void replacesDefinedPlaceholdersAndKeepsUnknownOnes() {
        Map<String, String> vars = new HashMap<>();
        vars.put("TOKEN", "abc$1\\def");
        vars.put("HOST", "api.example.com");
        vars.put("EMPTY", null);
        String template = "https://${HOST}/v1?token=${TOKEN}&keep=${UNKNOWN}&empty=${EMPTY}";

        assertEquals("https://api.example.com/v1?token=abc$1\\def&keep=${UNKNOWN}&empty=",
                EnvTemplateResolver.resolve(template, vars));
    }

    @Test
    void handlesNullAndEmptyInputs() {
        assertNull(EnvTemplateResolver.resolve(null, Map.of("A", "1")));
        assertEquals("plain", EnvTemplateResolver.resolve("plain", Map.of()));
        assertEquals("plain", EnvTemplateResolver.resolve("plain", null));
        assertEquals("${A}", EnvTemplateResolver.resolve("${A}", Map.of()));
        assertEquals("${1ABC}", EnvTemplateResolver.resolve("${1ABC}", Map.of("1ABC", "x")));
    }

    @Test
    void replacesMultipleOccurrencesAndJsonBodyValues() {
        Map<String, String> vars = Map.of("KEY", "k-1", "ID", "42");
        assertEquals("{\"key\":\"k-1\",\"again\":\"k-1\",\"id\":\"42\"}",
                EnvTemplateResolver.resolve("{\"key\":\"${KEY}\",\"again\":\"${KEY}\",\"id\":\"${ID}\"}", vars));
    }

    @Test
    void findsUnresolvedVariablesInOrderWithoutDuplicates() {
        Map<String, String> vars = Map.of("DEFINED", "x");
        assertEquals(java.util.List.of("MISSING_B", "MISSING_A"), EnvTemplateResolver.findUnresolved(
                "${MISSING_B}/${DEFINED}/${MISSING_B}/${MISSING_A}", vars));
        assertEquals(List.of(), EnvTemplateResolver.findUnresolved("no placeholders", vars));
        assertEquals(List.of("X"), EnvTemplateResolver.findUnresolved("${X}", null));
        assertEquals(List.of(), EnvTemplateResolver.findUnresolved(null, vars));
    }
}
