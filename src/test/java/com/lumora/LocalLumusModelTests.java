package com.lumora;

import com.lumora.service.LocalLumusModel;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class LocalLumusModelTests {
    @Test
    void optionalLoopbackAdapterUsesLocalProtocolAndFailsClosed() throws Exception {
        var json = new ObjectMapper();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            try {
                var body = json.readTree(exchange.getRequestBody().readAllBytes());
                if (!body.path("model").asText().equals("test-local") || body.path("stream").asBoolean()) {
                    exchange.sendResponseHeaders(400, -1);
                } else {
                    byte[] data = "{\"message\":{\"content\":\"Respuesta controlada del servidor de prueba\"}}".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, data.length);
                    exchange.getResponseBody().write(data);
                }
            } finally { exchange.close(); }
        });
        server.start();
        int port = server.getAddress().getPort();
        var adapter = new LocalLumusModel(true, "test-local", port, json);
        try {
            assertEquals("Respuesta controlada del servidor de prueba", adapter.answer("{}", "Resumen").orElseThrow());
            assertTrue(new LocalLumusModel(false, "test-local", port, json).answer("{}", "Resumen").isEmpty());
            assertThrows(IllegalArgumentException.class, () -> new LocalLumusModel(true, "remote-cloud", port, json));
        } finally { server.stop(0); }
        assertTrue(adapter.answer("{}", "Resumen").isEmpty());
    }
}
