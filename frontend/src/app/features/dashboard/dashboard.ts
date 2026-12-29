import {
  Component,
  inject,
  signal,
  computed,
  OnInit,
  input,
} from "@angular/core";
import { RouterLink } from "@angular/router";
import { DashboardCanvas } from "./dashboard-canvas";
import {
  Api,
  Auth,
  Snapshot,
  Store,
  errorMessage,
  euro,
  number,
  localDate,
  subtractDays,
  exportCsv,
} from "../../core/api";

@Component({
  selector: "app-dashboard",
  imports: [RouterLink, DashboardCanvas],
  template: `
    <header class="page-header">
      <div>
        <p class="eyebrow dark">DECISION INTELLIGENCE</p>
        <h1>{{ report() ? "Informe ejecutivo" : "Resumen ejecutivo" }}</h1>
        <p class="muted">
          {{
            report()
              ? "Analiza y exporta el rendimiento de tu empresa."
              : "Hola, " +
                auth.session()?.firstName +
                ". Así está evolucionando tu negocio."
          }}
        </p>
      </div>
      <div class="header-actions">
        <a class="secondary" routerLink="/lumus">Consultar a LUMUS ✦</a>
        <button class="secondary" (click)="exportData()" [disabled]="!data()">
          ↓ Exportar CSV
        </button>
        @if (report()) {
          <button class="primary" (click)="print()" [disabled]="!data()">
            Imprimir informe
          </button>
        } @else {
          <a class="primary" routerLink="/reports"
            >Ver informe <span>→</span></a
          >
        }
      </div>
    </header>
    <section class="filter-bar" aria-label="Filtros de datos">
      <div class="filter-presets">
        <button [class.selected]="preset() === '1'" (click)="range(1)">
          Hoy</button
        ><button [class.selected]="preset() === '7'" (click)="range(7)">
          7 días</button
        ><button [class.selected]="preset() === '30'" (click)="range(30)">
          30 días</button
        ><button [class.selected]="preset() === '90'" (click)="range(90)">
          90 días
        </button>
      </div>
      <div class="date-filters">
        <label
          >Desde
          <input
            type="date"
            [value]="from()"
            (change)="setDate('from', $event)"
            aria-label="Desde" /></label
        ><label
          >Hasta
          <input
            type="date"
            [value]="to()"
            (change)="setDate('to', $event)"
            aria-label="Hasta"
        /></label>
      </div>
      <select aria-label="Tienda" [value]="store()" (change)="setStore($event)">
        <option value="">Todas las tiendas</option>
        @for (s of stores(); track s.id) {
          <option [value]="s.id">{{ s.name }}</option>
        }
      </select>
      <button class="secondary compact" (click)="load()" [disabled]="loading()">
        ↻ Actualizar
      </button>
    </section>
    @if (error()) {
      <p role="alert" class="error">
        {{ error() }}
        <button class="link-button" (click)="load()">Reintentar</button>
      </p>
    }
    @if (loading()) {
      <div class="loading-panel">
        <span class="spinner"></span> Consultando indicadores…
      </div>
    }
    @if (data(); as d) {
      <div class="section-meta">
        <span
          ><span class="live-dot"></span> Datos de la API · {{ d.from }} —
          {{ d.to }}</span
        ><span>Comparación con el periodo anterior equivalente</span>
      </div>
      <section class="kpi-grid">
        @for (k of kpis(); track k.label) {
          <article class="card kpi">
            <div class="kpi-top">
              <span>{{ k.label }}</span
              ><span class="kpi-icon" [class]="k.tone">{{ k.icon }}</span>
            </div>
            <strong>{{ k.value }}</strong>
            <div class="kpi-bottom">
              @if (k.delta !== null) {
                <span class="delta" [class.down]="k.delta < 0"
                  >{{ k.delta >= 0 ? "↗" : "↘" }} {{ num(k.delta) }}%</span
                ><small>vs. periodo anterior</small>
              } @else {
                <small>{{ k.note }}</small>
              }
            </div>
          </article>
        }
      </section>
      @if (!report()) { <app-dashboard-canvas [data]="d" [stores]="stores()" /> } @else {
      <section class="dashboard-grid">
        <article class="card chart-card">
          <div class="card-heading">
            <div>
              <h2>Evolución de ventas</h2>
              <p>Facturación bruta por día · EUR</p>
            </div>
            <span class="legend"><i></i> Ventas</span>
          </div>
          @if (d.metrics.transactions === 0) {
            <div class="empty-chart">No hay ventas en el periodo.</div>
          } @else {
            <div class="chart-body">
              <div class="axis-labels">
                @for (tick of ticks(); track $index) {
                  <span>{{ money(tick) }}</span>
                }
              </div>
              <div class="bar-area">
                <div class="grid-lines">
                  <i></i><i></i><i></i><i></i><i></i>
                </div>
                <div class="bars">
                  @for (p of d.daily; track p.date) {
                    <div class="bar-slot">
                      <button
                        [style.height.%]="(p.revenue / chartMax()) * 100"
                        [class.zero-bar]="p.revenue === 0"
                        [class.current-bar]="selectedPoint()?.date === p.date"
                        (click)="selectedPoint.set(p)"
                        [attr.aria-label]="p.date + ': ' + money(p.revenue)"
                        [title]="p.date + ' · ' + money(p.revenue)"
                      ></button>
                    </div>
                  }
                </div>
                <div class="x-axis">
                  @for (label of chartLabels(); track label) {
                    <span>{{ label }}</span>
                  }
                </div>
              </div>
            </div>
          }
          @if (selectedPoint(); as p) {
            <div class="point-detail">
              <strong>{{ p.date }}</strong> · {{ money(p.revenue) }} ·
              {{ p.transactions }} transacciones
              <button class="link-button" (click)="selectedPoint.set(null)">
                Cerrar
              </button>
            </div>
          }
          <div class="chart-footer">
            <span>Total del periodo</span
            ><strong>{{ money(d.metrics.revenue) }}</strong>
          </div>
        </article>
        <article class="card target-card">
          <div class="card-heading">
            <div>
              <h2>Objetivo mensual</h2>
              <p>{{ d.targetPeriod }} · Facturación bruta</p>
            </div>
            <span class="kpi-icon blue">◎</span>
          </div>
          @if (d.monthlyGoal !== null) {
            <div class="donut-wrap">
              <div
                class="donut"
                [style.--progress]="Math.min(100, goalPercent()) + '%'"
              >
                <div>
                  <strong>{{ num(goalPercent()) }}%</strong
                  ><small>del objetivo</small>
                </div>
              </div>
            </div>
            <div class="target-values">
              <div>
                <span>Facturado hasta {{ d.to }}</span
                ><strong>{{ money(d.monthRevenue) }}</strong>
              </div>
              <div>
                <span>Objetivo de empresa</span
                ><strong>{{ money(d.monthlyGoal) }}</strong>
              </div>
            </div>
            <div class="target-progress">
              <i [style.width.%]="Math.min(100, goalPercent())"></i>
            </div>
          } @else {
            <div class="empty-chart">
              No existe un objetivo de empresa para esta selección.
            </div>
          }
          <a routerLink="/targets" class="text-link">Gestionar objetivos →</a>
        </article>
      </section>
      }
      <section class="dashboard-grid bottom-grid">
        <article class="card ranking">
          <div class="card-heading">
            <div>
              <h2>Rendimiento por tienda</h2>
              <p>Ranking del periodo seleccionado</p>
            </div>
            <a class="text-link" routerLink="/stores">Ver tiendas →</a>
          </div>
          @if (d.stores.length === 0) {
            <div class="empty">No hay tiendas registradas.</div>
          }
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Tienda</th>
                  <th>Transacciones</th>
                  <th>Facturación</th>
                  <th>Cuota</th>
                </tr>
              </thead>
              <tbody>
                @for (s of d.stores; track s.id) {
                  <tr>
                    <td>
                      <span class="store-dot"></span
                      ><strong>{{ s.name }}</strong>
                    </td>
                    <td>{{ num(s.transactions) }}</td>
                    <td>{{ money(s.revenue) }}</td>
                    <td>
                      <div class="mini-progress">
                        <i
                          [style.width.%]="
                            d.metrics.revenue
                              ? (100 * s.revenue) / d.metrics.revenue
                              : 0
                          "
                        ></i>
                      </div>
                      {{
                        num(
                          d.metrics.revenue
                            ? (100 * s.revenue) / d.metrics.revenue
                            : 0
                        )
                      }}%
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </article>
        <article class="card brief">
          <div class="brief-head">
            <span class="brief-symbol">✦</span>
            <div>
              <h2>Resumen de dirección</h2>
              <p>Análisis automático por reglas</p>
            </div>
          </div>
          <div class="brief-body">
            @for (rec of d.recommendations; track $index) {
              <div class="insight">
                <span class="insight-dot"></span>
                <p>{{ rec }}</p>
              </div>
            }
          </div>
          <small>No utiliza un modelo de IA ni realiza predicciones.</small
          ><a class="text-link" routerLink="/reports">Consultar informe →</a>
        </article>
      </section>
      <article class="card alerts">
        <div class="card-heading">
          <div>
            <h2>Alertas de inventario</h2>
            <p>Stock actual · no depende del periodo de ventas</p>
          </div>
          <a class="text-link" routerLink="/inventory">Abrir inventario →</a>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Referencia</th>
                <th>Tienda</th>
                <th>Stock actual</th>
                <th>Rango recomendado</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              @for (
                a of d.alerts.slice(0, showAllAlerts() ? d.alerts.length : 6);
                track a.id
              ) {
                <tr>
                  <td>
                    <strong>{{ a.product }}</strong>
                  </td>
                  <td>{{ a.store }}</td>
                  <td>{{ a.quantity }}</td>
                  <td>{{ a.minimum }}–{{ a.maximum }}</td>
                  <td>
                    <span
                      class="status"
                      [class.bad]="a.status === 'LOW'"
                      [class.warning]="a.status === 'EXCESS'"
                      >{{ a.status === "LOW" ? "Stock bajo" : "Exceso" }}</span
                    >
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="5" class="empty">
                    No hay desviaciones de inventario en la selección.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (d.alerts.length > 6) {
          <button class="secondary" (click)="showAllAlerts.update((v) => !v)">
            {{
              showAllAlerts()
                ? "Mostrar menos"
                : "Ver las " + d.alerts.length + " alertas"
            }}
          </button>
        }
      </article>
      <footer class="data-note">
        Facturación = subtotal neto + impuestos. Ticket medio = facturación /
        transacciones. No se calcula margen sin datos de coste.
      </footer>
    }
  `,
})
export class Dashboard implements OnInit {
  api = inject(Api);
  auth = inject(Auth);
  report = input(false);
  from = signal(subtractDays(29));
  to = signal(localDate());
  store = signal("");
  preset = signal("30");
  stores = signal<Store[]>([]);
  data = signal<Snapshot | null>(null);
  loading = signal(false);
  error = signal("");
  showAllAlerts = signal(false);
  selectedPoint = signal<Snapshot["daily"][number] | null>(null);
  private generation = 0;
  Math = Math;
  money = euro;
  num = number;
  kpis = computed(() => {
    const m = this.data()?.metrics;
    if (!m) return [];
    const delta = (a: number, b: number) =>
      b === 0 ? null : ((a - b) / b) * 100;
    return [
      {
        label: "Facturación bruta",
        value: euro(m.revenue),
        delta: delta(m.revenue, m.previousRevenue),
        note: "Sin base de comparación",
        icon: "↗",
        tone: "blue",
      },
      {
        label: "Transacciones",
        value: number(m.transactions),
        delta: delta(m.transactions, m.previousTransactions),
        note: "Sin base de comparación",
        icon: "▤",
        tone: "cyan",
      },
      {
        label: "Ticket medio",
        value: euro(m.averageTicket),
        delta: delta(m.averageTicket, m.previousAverageTicket),
        note: "Sin base de comparación",
        icon: "◎",
        tone: "violet",
      },
      {
        label: "Alertas de stock",
        value: number(m.lowStock + m.excessStock),
        delta: null,
        note: m.lowStock + " bajo mínimo · " + m.excessStock + " en exceso",
        icon: "!",
        tone: "amber",
      },
    ];
  });
  chartMax = computed(() => {
    const max = Math.max(
      1,
      ...(this.data()?.daily.map((x) => x.revenue) ?? []),
    );
    const step = 10 ** Math.floor(Math.log10(max));
    return Math.ceil(max / step) * step;
  });
  ticks = computed(() =>
    [1, 0.75, 0.5, 0.25, 0].map((n) => n * this.chartMax()),
  );
  chartLabels = computed(() => {
    const d = this.data()?.daily ?? [];
    if (!d.length) return [];
    return [
      ...new Set([
        0,
        Math.floor((d.length - 1) / 3),
        Math.floor(((d.length - 1) * 2) / 3),
        d.length - 1,
      ]),
    ].map((i) => d[i].date.slice(5).split("-").reverse().join("/"));
  });
  goalPercent = computed(() => {
    const d = this.data();
    return d?.monthlyGoal ? (d.monthRevenue / d.monthlyGoal) * 100 : 0;
  });
  async ngOnInit() {
    try {
      this.stores.set(await this.api.list<Store>("stores"));
    } catch (e) {
      this.error.set(errorMessage(e));
    }
    await this.load();
  }
  range(days: number) {
    this.from.set(subtractDays(days - 1));
    this.to.set(localDate());
    this.preset.set(String(days));
    void this.load();
  }
  setDate(which: "from" | "to", event: Event) {
    const value = (event.target as HTMLInputElement).value;
    (which === "from" ? this.from : this.to).set(value);
    this.preset.set("");
    void this.load();
  }
  setStore(e: Event) {
    this.store.set((e.target as HTMLSelectElement).value);
    void this.load();
  }
  async load() {
    const generation = ++this.generation;
    this.error.set("");
    this.data.set(null);
    this.selectedPoint.set(null);
    if (!this.from() || !this.to() || this.from() > this.to()) {
      this.loading.set(false);
      this.error.set("Selecciona un intervalo de fechas válido.");
      return;
    }
    this.loading.set(true);
    try {
      const response = await this.api.dashboard(
        this.from(),
        this.to(),
        this.store(),
      );
      if (generation === this.generation) this.data.set(response);
    } catch (e) {
      if (generation === this.generation) this.error.set(errorMessage(e));
    } finally {
      if (generation === this.generation) this.loading.set(false);
    }
  }
  exportData() {
    const d = this.data();
    if (!d) return;
    exportCsv("lumora-informe-" + d.to, [
      [
        "Desde",
        "Hasta",
        "Facturación EUR",
        "Transacciones",
        "Ticket medio EUR",
        "Stock bajo",
        "Exceso",
      ],
      [
        d.from,
        d.to,
        d.metrics.revenue,
        d.metrics.transactions,
        d.metrics.averageTicket,
        d.metrics.lowStock,
        d.metrics.excessStock,
      ],
      [],
      ["Fecha", "Facturación EUR", "Transacciones"],
      ...d.daily.map((p) => [p.date, p.revenue, p.transactions]),
      [],
      ["Tienda", "Facturación EUR", "Transacciones"],
      ...d.stores.map((s) => [s.name, s.revenue, s.transactions]),
      [],
      ["Producto", "Tienda", "Cantidad", "Mínimo", "Máximo", "Estado"],
      ...d.alerts.map((a) => [
        a.product,
        a.store,
        a.quantity,
        a.minimum,
        a.maximum,
        a.status,
      ]),
    ]);
  }
  print() {
    window.print();
  }
}
