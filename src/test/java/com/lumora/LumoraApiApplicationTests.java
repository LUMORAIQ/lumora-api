package com.lumora;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.*;

import java.net.URI;
import java.net.http.*;
import java.time.LocalDate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class LumoraApiApplicationTests {
    @LocalServerPort int port;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    private HttpResponse<String> send(String method, String path, String token, String body)
            throws Exception {
        var b =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api" + path))
                        .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        return http.send(
                b.method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode read(HttpResponse<String> response) {
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private JsonNode login(String email) throws Exception {
        return read(
                send(
                        "POST",
                        "/auth/login",
                        null,
                        "{\"email\":\"" + email + "\",\"password\":\"LumoraDemo2026!\"}"));
    }

    @Test
    void accessAndTenantIsolation() throws Exception {
        assertEquals(401, send("GET", "/dashboard", null, null).statusCode());
        assertEquals(
                401,
                send(
                                "POST",
                                "/auth/login",
                                null,
                                "{\"email\":\"demo@lumora.local\",\"password\":\"wrong\"}")
                        .statusCode());
        var admin = login("demo@lumora.local");
        var other = login("other@lumora.local");
        String a = admin.get("token").asText(), b = other.get("token").asText();
        JsonNode products = read(send("GET", "/products", a, null));
        assertTrue(products.size() > 0);
        long product = products.get(0).get("id").asLong();
        assertEquals(0, read(send("GET", "/products", b, null)).size());
        assertEquals(404, send("GET", "/products/" + product, b, null).statusCode());
        assertEquals(404, send("DELETE", "/products/" + product, b, null).statusCode());
        String viewer = login("viewer@lumora.local").get("token").asText();
        assertEquals(403, send("POST", "/stores", viewer, "{}").statusCode());
        assertEquals(403, send("GET", "/users", viewer, null).statusCode());
        assertEquals(400, send("POST", "/stores", a, "{}").statusCode());
        var otherCompany = other.get("companyId").asLong();
        assertEquals(
                404,
                send(
                                "POST",
                                "/stores",
                                a,
                                "{\"name\":\"Foreign\",\"city\":\"City\",\"country\":\"ES\",\"active\":true,\"companyId\":"
                                        + otherCompany
                                        + "}")
                        .statusCode());
        assertEquals(1, read(send("GET", "/companies", b, null)).size());
    }

    @Test
    void dashboardAndSaleTransaction() throws Exception {
        String a = login("demo@lumora.local").get("token").asText();
        var snapshot = read(send("GET", "/dashboard", a, null));
        assertTrue(snapshot.get("metrics").get("revenue").decimalValue().signum() > 0);
        assertEquals(30, snapshot.get("daily").size());
        long store = read(send("GET", "/stores", a, null)).get(0).get("id").asLong();
        long product = read(send("GET", "/products", a, null)).get(0).get("id").asLong();
        String sale =
                "{\"saleDate\":\""
                        + LocalDate.now().minusDays(1)
                        + "T12:00:00\",\"saleType\":\"POS\",\"paymentMethod\":\"CARD\",\"storeId\":"
                        + store
                        + ",\"items\":[{\"productId\":"
                        + product
                        + ",\"quantity\":2,\"unitPrice\":10,\"discount\":1,\"tax\":2}]}";
        var created = send("POST", "/sales", a, sale);
        assertEquals(201, created.statusCode(), created.body());
        var ticket = json.readTree(created.body());
        assertEquals(
                0, ticket.get("total").decimalValue().compareTo(new java.math.BigDecimal("21")));
        long id = ticket.get("id").asLong();
        assertEquals(
                200,
                send("PUT", "/sales/" + id, a, sale.replace("\"quantity\":2", "\"quantity\":3"))
                        .statusCode());
        long before =
                read(send("GET", "/dashboard", a, null))
                        .get("metrics")
                        .get("transactions")
                        .asLong();
        assertEquals(
                404,
                send(
                                "POST",
                                "/sales/import",
                                a,
                                "{\"sales\":["
                                        + sale
                                        + ","
                                        + sale.replace(
                                                "\"productId\":" + product, "\"productId\":999999")
                                        + "]}")
                        .statusCode());
        assertEquals(
                before,
                read(send("GET", "/dashboard", a, null))
                        .get("metrics")
                        .get("transactions")
                        .asLong());
        assertEquals(204, send("DELETE", "/sales/" + id, a, null).statusCode());
    }

    @Test
    void administrationAndInventory() throws Exception {
        var admin = login("demo@lumora.local");
        String token = admin.get("token").asText();
        long company = admin.get("companyId").asLong();
        long department = read(send("GET", "/departments", token, null)).get(0).get("id").asLong();
        long viewer = 0;
        for (var role : read(send("GET", "/roles", token, null)))
            if (role.get("name").asText().equals("VIEWER")) viewer = role.get("id").asLong();
        assertTrue(viewer > 0);
        String draft =
                "{\"firstName\":\"Test\",\"lastName\":\"Account\",\"email\":\"qa@lumora.local\",\"password\":\"TemporaryQA123!\",\"active\":true,\"companyId\":"
                        + company
                        + ",\"departmentId\":"
                        + department
                        + ",\"roleId\":"
                        + viewer
                        + "}";
        var create = send("POST", "/users", token, draft);
        assertEquals(201, create.statusCode(), create.body());
        long userId = json.readTree(create.body()).get("id").asLong();
        var login =
                read(
                        send(
                                "POST",
                                "/auth/login",
                                null,
                                "{\"email\":\"qa@lumora.local\",\"password\":\"TemporaryQA123!\"}"));
        String viewerToken = login.get("token").asText();
        assertEquals(403, send("GET", "/users", viewerToken, null).statusCode());
        assertEquals(
                200,
                send(
                                "PUT",
                                "/users/" + userId,
                                token,
                                draft.replace("\"active\":true", "\"active\":false"))
                        .statusCode());
        assertEquals(401, send("GET", "/dashboard", viewerToken, null).statusCode());
        assertEquals(204, send("DELETE", "/users/" + userId, token, null).statusCode());
        var row = read(send("GET", "/inventory", token, null)).get(0);
        long inventoryId = row.get("id").asLong();
        String stock =
                "{\"quantity\":5,\"minimumStock\":10,\"maximumStock\":30,\"storeId\":"
                        + row.get("storeId").asLong()
                        + ",\"productId\":"
                        + row.get("productId").asLong()
                        + "}";
        var updated = read(send("PUT", "/inventory/" + inventoryId, token, stock));
        assertEquals("LOW", updated.get("status").asText());
        assertEquals(
                400,
                send(
                                "PUT",
                                "/inventory/" + inventoryId,
                                token,
                                stock.replace("\"maximumStock\":30", "\"maximumStock\":3"))
                        .statusCode());
        assertEquals(409, send("POST", "/inventory", token, stock).statusCode());
        var movements = read(send("GET", "/inventory/movements", token, null));
        assertEquals(inventoryId, movements.get(0).get("inventoryId").asLong());
        assertEquals(5, movements.get(0).get("currentQuantity").asInt());
        assertEquals(5 - row.get("quantity").asInt(), movements.get(0).get("delta").asInt());
        String otherToken = login("other@lumora.local").get("token").asText();
        assertEquals(0, read(send("GET", "/inventory/movements", otherToken, null)).size());
        String reader = login("viewer@lumora.local").get("token").asText();
        assertTrue(read(send("GET", "/inventory/movements", reader, null)).size() > 0);
        assertEquals(403, send("PUT", "/inventory/" + inventoryId, reader, stock).statusCode());
        assertEquals(
                400,
                send(
                                "PUT",
                                "/inventory/" + inventoryId,
                                token,
                                stock.replace(
                                        "\"productId\":" + row.get("productId").asLong(),
                                        "\"productId\":99999"))
                        .statusCode());
    }

    @Test
    void managerCatalogAndStockLifecycle() throws Exception {
        var manager = login("manager@lumora.local");
        String token = manager.get("token").asText();
        long company = manager.get("companyId").asLong();
        assertEquals(403, send("GET", "/users", token, null).statusCode());
        long supplier = read(send("GET", "/suppliers", token, null)).get(0).get("id").asLong();
        long store = read(send("GET", "/stores", token, null)).get(0).get("id").asLong();
        String productInput =
                """
                {"sku":"QA-FINAL","name":"Artículo QA","category":"Pruebas","unitPrice":3.50,"status":"ACTIVE","companyId":%d,"supplierId":%d}
                """
                        .formatted(company, supplier);
        var product = read(send("POST", "/products", token, productInput));
        long productId = product.get("id").asLong();
        assertEquals("Pruebas", product.get("category").asText());
        var changed =
                read(
                        send(
                                "PUT",
                                "/products/" + productId,
                                token,
                                productInput.replace("Pruebas", "Alimentación")));
        assertEquals("Alimentación", changed.get("category").asText());
        String input =
                """
                {"quantity":20,"minimumStock":5,"maximumStock":100,"storeId":%d,"productId":%d,"reason":"Recepción inicial"}
                """
                        .formatted(store, productId);
        long id = read(send("POST", "/inventory", token, input)).get("id").asLong();
        assertEquals(
                "OPENING",
                read(send("GET", "/inventory/movements", token, null))
                        .get(0)
                        .get("movementType")
                        .asText());
        assertEquals(
                200,
                send(
                                "PUT",
                                "/inventory/" + id,
                                token,
                                input.replace("\"quantity\":20", "\"quantity\":30")
                                        .replace("Recepción inicial", "Reposición"))
                        .statusCode());
        var event = read(send("GET", "/inventory/movements", token, null)).get(0);
        assertEquals("IN", event.get("movementType").asText());
        assertEquals(10, event.get("delta").asInt());
        assertEquals("Reposición", event.get("reason").asText());
        assertEquals(204, send("DELETE", "/inventory/" + id, token, null).statusCode());
        assertEquals(
                "CLOSED",
                read(send("GET", "/inventory/movements", token, null))
                        .get(0)
                        .get("movementType")
                        .asText());
        assertEquals(204, send("DELETE", "/products/" + productId, token, null).statusCode());
    }

    @Test
    void lumusUsesOwnCompanyAndPrivateExecutivePreferences() throws Exception {
        assertEquals(401, send("GET", "/lumus", null, null).statusCode());
        var admin = login("demo@lumora.local").get("token").asText();
        var viewer = login("viewer@lumora.local").get("token").asText();
        var other = login("other@lumora.local").get("token").asText();
        var initial = read(send("GET", "/lumus", admin, null));
        assertEquals("RULES", initial.get("mode").asText());
        var profile = read(send("PUT", "/lumus/profile", viewer,
                json.writeValueAsString(java.util.Map.of("priority", "INVENTORY", "risk", "CAUTIOUS", "strategy", "Prioridad privada de prueba"))));
        assertEquals("INVENTORY", profile.get("priority").asText());
        assertEquals("INVENTORY", read(send("GET", "/lumus", viewer, null)).get("profile").get("priority").asText());
        assertFalse(read(send("GET", "/lumus", admin, null)).toString().contains("Prioridad privada de prueba"));
        assertFalse(read(send("GET", "/lumus", other, null)).toString().contains("Prioridad privada de prueba"));
        var end = LocalDate.now();
        var question = json.writeValueAsString(java.util.Map.of(
                "question", "¿Qué priorizarías hoy?", "from", end.minusDays(29).toString(), "to", end.toString()));
        var answer = read(send("POST", "/lumus/ask", viewer, question));
        assertEquals("RULES", answer.get("mode").asText());
        assertTrue(answer.get("answer").asText().contains("prioridad de inventario"));
        assertTrue(answer.get("evidence").size() >= 3);
        assertFalse(read(send("POST", "/lumus/ask", other, question)).toString().contains("Prioridad privada de prueba"));
        assertEquals(400, send("POST", "/lumus/ask", admin, "{}").statusCode());
        assertEquals(400, send("PUT", "/lumus/profile", viewer, "{}").statusCode());
        var unsupported = json.writeValueAsString(java.util.Map.of(
                "question", "¿Cuál es el margen?", "from", end.minusDays(29).toString(), "to", end.toString()));
        assertEquals("Datos insuficientes para esa decisión",
                read(send("POST", "/lumus/ask", admin, unsupported)).get("title").asText());
        assertEquals(200, send("PUT", "/lumus/profile", viewer,
                json.writeValueAsString(java.util.Map.of("priority", "BALANCED", "risk", "BALANCED", "strategy", ""))).statusCode());
    }
    @Test
    void lumusMemoryCanBeAddedEditedDeletedAndIsBounded() throws Exception {
        var viewer = login("viewer@lumora.local").get("token").asText();
        var admin = login("demo@lumora.local").get("token").asText();
        var other = login("other@lumora.local").get("token").asText();
        var entries = java.util.List.of(java.util.Map.of("id", "growth", "text", "Crecimiento privado"),
                java.util.Map.of("id", "stock", "text", "Optimizar existencias"));
        var body = new java.util.HashMap<String,Object>();
        body.put("priority", "GROWTH"); body.put("risk", "CAUTIOUS"); body.put("directives", entries);
        var saved = read(send("PUT", "/lumus/profile", viewer, json.writeValueAsString(body)));
        assertEquals(2, saved.get("directives").size());
        assertFalse(read(send("GET", "/lumus", admin, null)).toString().contains("Crecimiento privado"));
        assertFalse(read(send("GET", "/lumus", other, null)).toString().contains("Crecimiento privado"));
        body.put("directives", java.util.List.of(java.util.Map.of("id", "growth", "text", "Meta revisada")));
        assertEquals(200, send("PUT", "/lumus/profile", viewer, json.writeValueAsString(body)).statusCode());
        var persisted = read(send("GET", "/lumus", viewer, null)).get("profile").get("directives");
        assertEquals(1, persisted.size()); assertEquals("Meta revisada", persisted.get(0).get("text").asText());
        body.put("directives", java.util.stream.IntStream.range(0, 21).mapToObj(n ->
                java.util.Map.of("id", "p" + n, "text", "Preferencia " + n)).toList());
        assertEquals(400, send("PUT", "/lumus/profile", viewer, json.writeValueAsString(body)).statusCode());
        body.put("directives", java.util.List.of(java.util.Map.of("id", "same", "text", "a"),
                java.util.Map.of("id", "same", "text", "b")));
        assertEquals(400, send("PUT", "/lumus/profile", viewer, json.writeValueAsString(body)).statusCode());
        body.put("directives", java.util.List.of());
        assertEquals(200, send("PUT", "/lumus/profile", viewer, json.writeValueAsString(body)).statusCode());
        assertEquals(0, read(send("GET", "/lumus", viewer, null)).get("profile").get("directives").size());
        assertEquals("", read(send("GET", "/lumus", viewer, null)).get("profile").get("strategy").asText());
    }

}
