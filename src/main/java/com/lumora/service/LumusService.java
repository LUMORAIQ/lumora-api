package com.lumora.service;

import com.lumora.dto.LumusDTO.*;
import com.lumora.entity.User;
import com.lumora.repository.UserRepository;
import com.lumora.security.TenantContext;
import java.math.*;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class LumusService {
    private final TenantContext tenant;
    private final UserRepository users;
    private final DashboardService dashboard;
    private final LocalLumusModel model;
    private final ObjectMapper json;

    public LumusService(TenantContext tenant, UserRepository users, DashboardService dashboard,
                        LocalLumusModel model, ObjectMapper json) {
        this.tenant = tenant;
        this.users = users;
        this.dashboard = dashboard;
        this.model = model;
        this.json = json;
    }

    private Profile profile(User user) {
        List<Directive> directives;
        if (user.getLumusDirectives() == null) {
            var legacy = Objects.toString(user.getLumusStrategy(), "").strip();
            directives = legacy.isBlank() ? List.of() : List.of(new Directive("legacy", legacy));
        } else {
            var items = json.readTree(user.getLumusDirectives());
            var result = new ArrayList<Directive>();
            for (var item : items) result.add(new Directive(item.get("id").asText(), item.get("text").asText()));
            directives = List.copyOf(result);
        }
        return new Profile(user.getLumusPriority() == null ? Priority.BALANCED : Priority.valueOf(user.getLumusPriority()),
                user.getLumusRisk() == null ? Risk.BALANCED : Risk.valueOf(user.getLumusRisk()),
                directives.isEmpty() ? "" : directives.getFirst().text(), directives);
    }

    @Transactional(readOnly = true)
    public Overview overview() {
        var user = tenant.user();
        return new Overview(profile(user), model.configured(), "RULES", user.getCompany().getName(), user.getFirstName());
    }

    @Transactional
    public Profile save(Profile profile) {
        var user = tenant.user();
        user.setLumusPriority(profile.priority().name());
        user.setLumusRisk(profile.risk().name());
        var directives = profile.directives();
        if (directives == null) {
            var legacy = Objects.toString(profile.strategy(), "").strip();
            directives = profile.strategy() == null ? profile(user).directives() :
                    legacy.isBlank() ? List.of() : List.of(new Directive("legacy", legacy));
        }
        var ids = new HashSet<String>();
        var normalized = new ArrayList<Directive>();
        int total = 0;
        for (var directive : directives) {
            var text = directive.text().strip();
            total += text.length();
            if (!ids.add(directive.id()) || text.isBlank())
                throw TenantErrors.invalid("Cada directriz debe tener un identificador único y texto.");
            normalized.add(new Directive(directive.id(), text));
        }
        if (normalized.size() > 20 || total > 5000)
            throw TenantErrors.invalid("Máximo 20 directrices y 5000 caracteres en conjunto.");
        user.setLumusDirectives(json.writeValueAsString(normalized));
        user.setLumusStrategy(normalized.isEmpty() ? "" : normalized.getFirst().text());
        users.save(user);
        return profile(user);
    }

    public Answer ask(Question question) {
        // The dashboard obtains company identity from the authenticated account, never the request.
        var s = dashboard.snapshot(question.from(), question.to(), null);
        var p = profile(tenant.user());
        var basic = rules(question.question(), s, p);
        if (!model.configured()) return basic;
        // Only aggregate company metrics; no emails, identifiers, credentials, individual sales or employee records.
        var context = new LinkedHashMap<String,Object>();
        context.put("period", basic.period());
        context.put("metrics", s.metrics());
        context.put("topStores", s.stores().stream().limit(5).map(b -> Map.of("name", b.name(), "revenue", b.revenue(), "transactions", b.transactions())).toList());
        context.put("stockAlerts", s.alerts().stream().limit(8).map(a -> Map.of("store", a.store(), "product", a.product(), "quantity", a.quantity(), "minimum", a.minimum(), "maximum", a.maximum(), "status", a.status())).toList());
        context.put("monthlyGoal", s.monthlyGoal());
        context.put("monthRevenue", s.monthRevenue());
        context.put("executivePreferences", Map.of("priority", p.priority(), "risk", p.risk(),
                "directives", p.directives().stream().map(Directive::text).toList()));
        if (question.recentQuestions() != null) context.put("recentQuestions", question.recentQuestions());
        context.put("dataBoundary", "Gross revenue in EUR, current inventory snapshot; no costs, margin, HR, forecasts or cash balance.");
        var answer = model.answer(json.writeValueAsString(context), question.question());
        if (answer.isPresent()) return new Answer("LOCAL_MODEL", "Análisis de LUMUS", answer.get(), basic.actions(), basic.evidence(), basic.period(),
                "Texto generado por un modelo local; verifica las conclusiones contra los indicadores. Las acciones sugeridas por reglas no se ejecutan.");
        return new Answer("RULES_FALLBACK", basic.title(), basic.answer(), basic.actions(), basic.evidence(), basic.period(),
                "Modelo local no disponible u ocupado. Respuesta del motor de reglas, sin envío a servicios externos. " + basic.limitation());
    }

    private Answer rules(String question, DashboardService.Snapshot s, Profile p) {
        var q = Normalizer.normalize(question.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        var m = s.metrics();
        String period = s.from() + " — " + s.to();
        var evidence = new ArrayList<Evidence>();
        var actions = new ArrayList<String>();
        String title, body;
        String limitation = "Análisis basado en reglas y datos disponibles. La decisión final corresponde a dirección.";
        boolean missing = q.matches(".*(margen|beneficio|coste|costo|nomina|merma|rrhh|recursos humanos|tesorer|cash flow|prevision|predic|logistic).*");
        boolean stock = q.matches(".*(inventario|stock|reposicion|riesgo|rotacion|compra).*");
        boolean goal = q.matches(".*(objetivo|meta|kpi).*");
        boolean store = q.matches(".*(tienda|sucursal|locales|ranking).*");
        boolean sales = q.matches(".*(venta|factura|ingreso|transaccion|ticket).*");
        boolean summary = q.matches(".*(hoy|priori|resumen|decision|decidir|recomiend|recomenda|haria|negocio|situacion|direccion).*");
        if (missing) {
            title = "Datos insuficientes para esa decisión";
            body = "LUMORA todavía no registra costes, margen, recursos humanos, mermas ni previsiones. No sería fiable deducirlos de la facturación. Puedo analizar ventas, tiendas, inventario y objetivos de ingresos.";
            actions.add("Define e incorpora la fuente de datos necesaria antes de estimar el impacto.");
        } else if (stock) {
            title = "Riesgos de inventario";
            body = "Hay " + m.lowStock() + " referencias por debajo del mínimo y " + m.excessStock() + " por encima del máximo. Estos son niveles actuales, no una predicción de demanda.";
            evidence.add(new Evidence("Bajo mínimo", m.lowStock().toString(), "Inventario actual"));
            evidence.add(new Evidence("Sobre máximo", m.excessStock().toString(), "Inventario actual"));
            if (!s.alerts().isEmpty()) {
                var a = s.alerts().getFirst();
                body += " Ejemplo: " + a.product() + " en " + a.store() + " dispone de " + a.quantity() + " unidades (mínimo " + a.minimum() + ", máximo " + a.maximum() + ").";
            }
            if (m.lowStock() > 0) actions.add("Revisar las referencias con rotura potencial y confirmar plazos de reposición.");
            if (m.excessStock() > 0) actions.add("Comprobar rotación y pedidos pendientes antes de ampliar compras.");
        } else if (goal) {
            title = "Seguimiento del objetivo mensual";
            evidence.add(new Evidence("Facturación del mes", money(s.monthRevenue()), "Ventas · " + s.targetPeriod()));
            if (s.monthlyGoal() == null) {
                body = "No hay un objetivo configurado para " + s.targetPeriod() + ". La facturación mensual acumulada es " + money(s.monthRevenue()) + ".";
                actions.add("Definir una meta de ingresos con dirección.");
            } else {
                var gap = s.monthlyGoal().subtract(s.monthRevenue());
                var progress = s.monthRevenue().multiply(BigDecimal.valueOf(100)).divide(s.monthlyGoal(), 1, RoundingMode.HALF_UP);
                body = "El objetivo para " + s.targetPeriod() + " es " + money(s.monthlyGoal()) + ". Llevamos " + progress + "%, con " + money(s.monthRevenue()) + " facturados. "
                        + (gap.signum() > 0 ? "Faltan " + money(gap) + " para alcanzarlo." : "El objetivo está alcanzado.");
                evidence.add(new Evidence("Objetivo", money(s.monthlyGoal()), "Objetivos KPI"));
                if (gap.signum() > 0) actions.add("Contrastar la brecha con ventas diarias y capacidad de las tiendas.");
            }
        } else if (store) {
            title = "Rendimiento por tienda";
            if (s.stores().isEmpty()) body = "No hay tiendas disponibles en esta empresa.";
            else {
                var best = s.stores().getFirst(); var last = s.stores().getLast();
                body = "En el periodo, " + best.name() + " lidera la facturación con " + money(best.revenue()) + " y " + best.transactions() + " transacciones.";
                if (s.stores().size() > 1) body += " " + last.name() + " registra la menor facturación (" + money(last.revenue()) + "). Esto no implica un menor margen ni identifica la causa.";
                evidence.add(new Evidence("Mayor facturación · " + best.name(), money(best.revenue()), "Ventas por tienda"));
                if (s.stores().size() > 1) evidence.add(new Evidence("Menor facturación · " + last.name(), money(last.revenue()), "Ventas por tienda"));
                actions.add("Comparar tráfico, ticket, disponibilidad y contexto comercial antes de intervenir.");
            }
        } else if (sales || summary) {
            title = summary ? "Prioridades para dirección" : "Evolución de ventas";
            body = "La facturación bruta del periodo es " + money(m.revenue()) + " en " + m.transactions() + " transacciones, frente a " + money(m.previousRevenue()) + " del periodo anterior equivalente. El ticket medio es " + money(m.averageTicket()) + ".";
            evidence.add(new Evidence("Facturación", money(m.revenue()), "Ventas del periodo"));
            evidence.add(new Evidence("Periodo previo", money(m.previousRevenue()), "Ventas comparables"));
            evidence.add(new Evidence("Ticket medio", money(m.averageTicket()), "Ventas del periodo"));
            switch (p.priority()) {
                case INVENTORY -> { body += " Dada tu prioridad de inventario, revisaría antes los " + m.lowStock() + " casos bajo mínimo y los " + m.excessStock() + " excesos."; actions.add("Contrastar el stock con las próximas reposiciones."); }
                case TARGET -> { body += " Dada tu prioridad de objetivos, revisaría el avance mensual y las brechas frente a la meta."; actions.add("Abrir Objetivos KPI y comprobar la facturación acumulada."); }
                case GROWTH -> { body += " Dada tu prioridad de crecimiento, pondría el foco en facturación por tienda, transacciones y ticket medio."; actions.add("Identificar qué tiendas explican el rendimiento comercial."); }
                case BALANCED -> actions.add("Evaluar conjuntamente ventas, disponibilidad y avance del objetivo.");
            }
            if (m.lowStock() > 0) actions.add("Atender las referencias por debajo del mínimo.");
            if (m.excessStock() > 0) actions.add("Revisar exceso de stock antes de nuevos pedidos.");
        } else {
            title = "¿Qué decisión quieres explorar?";
            body = "En modo guiado puedo responder preguntas sobre ventas, tiendas, inventario, objetivos y prioridades ejecutivas. Para otras preguntas se necesita el modelo local y datos adecuados.";
            actions.add("Prueba «¿Qué priorizarías hoy?» o «¿Qué tiendas tienen menor facturación?».");
        }
        if (!missing && !actions.isEmpty()) {
            switch (p.risk()) {
                case CAUTIOUS -> actions.add("Validar el impacto con los responsables antes de comprometer recursos.");
                case BOLD -> actions.add("Si los datos lo justifican, probar una intervención limitada y medir su efecto.");
                case BALANCED -> actions.add("Revisar el resultado con una métrica y un responsable.");
            }
        }
        if (!p.directives().isEmpty()) limitation += " Directrices guardadas (" + p.directives().size() + "): " +
                String.join(" · ", p.directives().stream().map(d -> "«" + d.text() + "»").toList()) +
                ". El modo guiado muestra estas directrices; solo el modelo local las interpreta libremente.";
        return new Answer("RULES", title, body, List.copyOf(actions), List.copyOf(evidence), period, limitation);
    }

    private String money(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES")).format(value);
    }
}
