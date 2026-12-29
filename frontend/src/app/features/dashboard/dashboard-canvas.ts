import { Component, computed, input, signal, OnInit, inject } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { Auth, Snapshot, Store, euro, number } from "../../core/api";

type Topic = "revenue" | "transactions" | "stores" | "inventory" | "goal";
type ChartType = "line" | "area" | "columns" | "bars" | "donut" | "map" | "progress";
interface Widget { id: string; topic: Topic; chart: ChartType; }
interface Datum { label: string; value: number; color: string; }
const COLORS = ["#2464ce", "#1a9ab0", "#7198d9", "#d0a04a", "#7488a7", "#6285a1"];
const TOPICS: Record<Topic, {label: string; choices: ChartType[]; detail: string}> = {
  revenue: { label: "Evolución de ventas", choices: ["area", "line", "columns"], detail: "Facturación bruta por día · EUR" },
  transactions: { label: "Transacciones", choices: ["columns", "area", "line"], detail: "Operaciones por día" },
  stores: { label: "Facturación por tienda", choices: ["donut", "bars", "map"], detail: "Distribución en el periodo · EUR" },
  inventory: { label: "Riesgos de inventario", choices: ["donut", "bars"], detail: "Referencias con desviación · stock actual" },
  goal: { label: "Objetivo mensual", choices: ["progress", "donut", "bars"], detail: "Facturación acumulada y objetivo · EUR" },
};
const CHARTS: Record<ChartType, string> = { area:"Área", line:"Línea", columns:"Columnas", bars:"Barras", donut:"Anillo", map:"Mapa", progress:"Progreso" };
const DEFAULTS: Widget[] = [
  { id: "q1", topic: "revenue", chart: "area" },
  { id: "q2", topic: "stores", chart: "donut" },
  { id: "q3", topic: "stores", chart: "map" },
  { id: "q4", topic: "goal", chart: "progress" },
];
// Approximate city centres, not individual store addresses. No requests to map providers.
const DEMO_CITIES: Record<string, [number, number]> = {
  santander: [-3.805,43.462], torrelavega: [-4.047,43.350],
  bilbao: [-2.935,43.263], oviedo: [-5.849,43.361],
};
@Component({
  selector: "app-dashboard-canvas",
  imports: [FormsModule],
  templateUrl: "./dashboard-canvas.html",
  styleUrl: "./dashboard-canvas.css",
})
export class DashboardCanvas implements OnInit {
  data = input.required<Snapshot>();
  stores = input.required<Store[]>();
  private auth = inject(Auth);
  widgets = signal<Widget[]>(DEFAULTS.map(w => ({...w})));
  editing = signal(false);
  storageWarning = signal("");
  details = signal<Record<string, Datum>>({});
  dragId: string | null = null;
  topics = Object.entries(TOPICS).map(([id, t]) => ({id: id as Topic, label: t.label}));
  chartNames = CHARTS;
  options = TOPICS;
  money = euro; num = number; Math = Math;
  private storageKey() { const s = this.auth.session(); return "lumora.dashboard.v3:" + s?.companyId + ":" + s?.email; }
  ngOnInit() {
    try {
      const raw = localStorage.getItem(this.storageKey());
      if (!raw) return;
      const parsed = JSON.parse(raw) as Widget[];
      if (Array.isArray(parsed) && parsed.length === DEFAULTS.length &&
          new Set(parsed.map(w => w.id)).size === DEFAULTS.length &&
          parsed.every(w => DEFAULTS.some(d => d.id === w.id) && TOPICS[w.topic]?.choices.includes(w.chart))) this.widgets.set(parsed);
    } catch { this.storageWarning.set("No se pudo recuperar el diseño local."); }
  }
  save(widgets: Widget[]) {
    this.widgets.set(widgets); this.details.set({});
    try { localStorage.setItem(this.storageKey(), JSON.stringify(widgets)); this.storageWarning.set(""); }
    catch { this.storageWarning.set("El diseño se ha aplicado, pero el navegador no permite guardarlo."); }
  }
  setTopic(id: string, value: string) {
    const topic = value as Topic;
    if (!TOPICS[topic]) return;
    this.save(this.widgets().map(w => w.id === id ? {...w, topic, chart: TOPICS[topic].choices[0]} : w));
  }
  setChart(id: string, value: string) {
    this.save(this.widgets().map(w => w.id === id && TOPICS[w.topic].choices.includes(value as ChartType) ? {...w, chart: value as ChartType} : w));
  }
  move(id: string, delta: number) {
    const list = [...this.widgets()], i = list.findIndex(w => w.id === id), target = i + delta;
    if (i < 0 || target < 0 || target >= list.length) return;
    [list[i], list[target]] = [list[target], list[i]]; this.save(list);
  }
  dragStart(e: DragEvent, id: string) { if (!this.editing()) return; this.dragId = id; e.dataTransfer?.setData("text/plain", id); }
  drop(e: DragEvent, id: string) {
    e.preventDefault();
    const dragId = this.dragId; this.dragId = null;
    if (!this.editing() || !dragId || dragId === id) return;
    const list = [...this.widgets()], from = list.findIndex(w => w.id === dragId), to = list.findIndex(w => w.id === id);
    if (from >= 0 && to >= 0) { const [moved] = list.splice(from, 1); list.splice(to, 0, moved); this.save(list); }
  }
  reset() { this.save(DEFAULTS.map(w => ({...w}))); }
  change(e: Event) { return (e.target as HTMLSelectElement).value; }
  series(topic: Topic): Datum[] {
    const d = this.data();
    if (topic === "revenue" || topic === "transactions") return d.daily.map(p => ({label: p.date, value: p[topic], color: COLORS[0]}));
    if (topic === "stores") return d.stores.map((s, i) => ({label:s.name, value:s.revenue, color:COLORS[i % COLORS.length]}));
    if (topic === "inventory") return [{label:"Bajo mínimo",value:d.metrics.lowStock,color:"#d59b3c"},{label:"Sobre máximo",value:d.metrics.excessStock,color:"#4b80cc"}];
    if (d.monthlyGoal === null) return [];
    return [{label:"Facturación acumulada", value:d.monthRevenue, color:COLORS[0]}, {label:"Pendiente", value:Math.max(0,d.monthlyGoal-d.monthRevenue),color:"#d5e0ee"}];
  }
  format(topic: Topic, v: number) { return topic === "transactions" || topic === "inventory" ? number(v) : euro(v); }
  total(points: Datum[]) { return points.reduce((sum,p) => sum + p.value, 0); }
  max(points: Datum[]) { const max = Math.max(1,...points.map(p => p.value)); const step = 10 ** Math.floor(Math.log10(max)); return Math.ceil(max/step)*step; }
  tick(topic: Topic, v: number) {
    const unit = topic === "revenue" ? " €" : "";
    return new Intl.NumberFormat("es-ES",{notation:"compact",maximumFractionDigits:1}).format(v) + unit;
  }
  x(index: number, length: number) { return length <= 1 ? 250 : 56 + 420 * index / (length-1); }
  y(value: number, max: number) { return 158 - 136 * value / max; }
  path(points: Datum[]) { const max = this.max(points); return points.map((p,i) => (i === 0 ? "M " : "L ") + this.x(i,points.length) + " " + this.y(p.value,max)).join(" "); }
  area(points: Datum[]) { return this.path(points) + " L " + this.x(points.length-1,points.length) + " 158 L " + this.x(0,points.length) + " 158 Z"; }
  labels(points: Datum[]) { return [...new Set([0,Math.floor((points.length-1)/2),points.length-1])].filter(i => i>=0 && i<points.length); }
  dateLabel(date: string) { return date.slice(5).split("-").reverse().join("/"); }
  select(w: Widget, point: Datum) { this.details.update(v => ({...v,[w.id]:point})); }
  clearDetail(id: string) { this.details.update(v => { const copy = {...v}; delete copy[id]; return copy; }); }
  donut(points: Datum[]) {
    const total = this.total(points);
    if (!total) return "#e7edf4";
    let at = 0;
    return "conic-gradient(" + points.filter(p => p.value > 0).map(p => {const from=at; at+=p.value/total*100; return p.color + " " + from + "% " + at + "%";}).join(",") + ")";
  }
  goalPercent = computed(() => {const d=this.data();return d.monthlyGoal ? d.monthRevenue/d.monthlyGoal*100 : 0;});
  points = computed(() => this.data().stores.flatMap((s, i) => {
    const store = this.stores().find(t => t.id === s.id);
    const city = store?.city ?? "";
    const coords = DEMO_CITIES[city.trim().toLowerCase()];
    const country = String(store?.["country"] ?? "").trim().toLowerCase();
    // Never apply the Spanish demo coordinates to a similarly named city abroad.
    return coords && ["españa","spain","espana"].includes(country) ? [{...s, city, lon:coords[0],lat:coords[1],color:COLORS[i%COLORS.length]}] : [];
  }));
  unlocated = computed(() => this.data().stores.length - this.points().length);
  mapX(lon: number) { return 48 + (lon + 6.15) / 3.55 * 402; }
  mapY(lat: number) { return 32 + (43.65 - lat) / .60 * 132; }
  mapRadius(revenue: number) { return 5 + 9 * Math.sqrt(Math.max(0,revenue) / Math.max(1,...this.points().map(p => p.revenue))); }
}
