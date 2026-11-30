package com.supsis.supsis_android_preview

import org.junit.Assert.assertEquals
import org.junit.Test

class SupsisChatViewUrlTest {
    @Test
    fun withoutChannel_opensDefaultChannel() {
        assertEquals("https://fillon.visitor.supsis.live", SupsisChatView.buildVisitorUrl("fillon"))
    }

    @Test
    fun blankChannel_isIgnored() {
        assertEquals("https://fillon.visitor.supsis.live", SupsisChatView.buildVisitorUrl("fillon", "  "))
    }

    @Test
    fun withChannel_addsChannelQueryParameter() {
        assertEquals(
            "https://fillon.visitor.supsis.live/?channel=6b0d262429ec63d2d57bbcbb",
            SupsisChatView.buildVisitorUrl("fillon", "6b0d262429ec63d2d57bbcbb")
        )
    }

    @Test
    fun channel_isUrlEncoded() {
        assertEquals(
            "https://fillon.visitor.supsis.live/?channel=a%26b%3Dc",
            SupsisChatView.buildVisitorUrl("fillon", "a&b=c")
        )
    }

    @Test
    fun panelAddress_isReducedToSubdomain() {
        assertEquals("fillon", SupsisChatView.normalizeDomainName("fillon.supsis.live"))
        assertEquals("fillon", SupsisChatView.normalizeDomainName("https://fillon.supsis.live/"))
    }

    @Test
    fun visitorAddressAndEmbedUrl_areReducedToSubdomain() {
        assertEquals("fillon", SupsisChatView.normalizeDomainName("fillon.visitor.supsis.live"))
        assertEquals("fillon", SupsisChatView.normalizeDomainName("fillon.betavisitor.supsis.live"))
        assertEquals(
            "fillon",
            SupsisChatView.normalizeDomainName("https://fillon.visitor.supsis.live/static/js/loader.js?channel=abc")
        )
    }

    @Test
    fun plainSubdomain_isKept() {
        assertEquals("fillon", SupsisChatView.normalizeDomainName("  Fillon "))
    }

    @Test
    fun panelAddressWithChannel_buildsVisitorUrl() {
        assertEquals(
            "https://fillon.visitor.supsis.live/?channel=6b0d262429ec63d2d57bbcbb",
            SupsisChatView.buildVisitorUrl("fillon.supsis.live", "6b0d262429ec63d2d57bbcbb")
        )
    }
}
