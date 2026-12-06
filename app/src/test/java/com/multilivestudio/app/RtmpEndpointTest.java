package com.multilivestudio.app;

import static org.junit.Assert.*;
import org.junit.Test;

public class RtmpEndpointTest {
    @Test public void acceptsRtmpAndRtmpsServerUrls() {
        assertTrue(RtmpEndpoint.isValidServerUrl("rtmp://live.example.com/app"));
        assertTrue(RtmpEndpoint.isValidServerUrl("rtmps://live.example.com:443/app/"));
    }

    @Test public void rejectsUnsafeOrMalformedServerUrls() {
        assertFalse(RtmpEndpoint.isValidServerUrl("https://live.example.com/app"));
        assertFalse(RtmpEndpoint.isValidServerUrl("rtmp:///app"));
        assertFalse(RtmpEndpoint.isValidServerUrl("rtmp://user:pass@live.example.com/app"));
        assertFalse(RtmpEndpoint.isValidServerUrl("rtmp://live.example.com/app?token=x"));
        assertFalse(RtmpEndpoint.isValidServerUrl("rtmp://live.example.com:70000/app"));
        assertFalse(RtmpEndpoint.isValidServerUrl("rtmp://live example.com/app"));
    }

    @Test public void composesEndpointAndRemovesTrailingSlash() {
        assertEquals("rtmps://live.example.com/app/stream-key",
            RtmpEndpoint.buildEndpoint("rtmps://live.example.com/app/", "stream-key"));
    }

    @Test public void rejectsEmptyOrMalformedStreamKeys() {
        assertNull(RtmpEndpoint.buildEndpoint("rtmp://live.example.com/app", ""));
        assertNull(RtmpEndpoint.buildEndpoint("rtmp://live.example.com/app", "key with spaces"));
        assertNull(RtmpEndpoint.buildEndpoint("https://live.example.com/app", "key"));
    }
}
