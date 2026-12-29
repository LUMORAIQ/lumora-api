import { Component, OnInit, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { RouterLink } from "@angular/router";
import { Api, errorMessage, localDate, subtractDays } from "../../core/api";

type Priority = "BALANCED" | "GROWTH" | "INVENTORY" | "TARGET";
type Risk = "CAUTIOUS" | "BALANCED" | "BOLD";
interface Profile { priority: Priority; risk: Risk; strategy: string; }
interface Overview { profile: Profile; localConfigured: boolean; mode: "RULES"; company: string; executive: string; }
interface Answer {
  mode: "RULES" | "RULES_FALLBACK" | "LOCAL_MODEL";
  title: string; answer: string; actions: string[];
  evidence: { label: string; value: string; source: string }[];
  period: string; limitation: string;
}
interface Turn { question: string; answer: Answer; }
@Component({
  selector: "app-lumus",
  imports: [FormsModule, RouterLink],
  styleUrl: "./lumus.css",
  templateUrl: "./lumus.html",
})
export class Lumus implements OnInit {
  api = inject(Api);
  overview = signal<Overview | null>(null);
  loading = signal(true);
  busy = signal(false);
  saving = signal(false);
  error = signal("");
  profileError = signal("");
  saved = signal(false);
  turns = signal<Turn[]>([]);
  from = subtractDays(29);
  to = localDate();
  question = "";
  profile: Profile = { priority: "BALANCED", risk: "BALANCED", strategy: "" };
  prompts = [
    { title: "Resumen de dirección", caption: "Qué merece tu atención hoy", question: "¿Qué priorizarías hoy?" },
    { title: "Inventario y riesgos", caption: "Reposiciones y excesos de stock", question: "¿Qué riesgos de inventario detectas?" },
    { title: "Rendimiento comercial", caption: "Compara tus tiendas", question: "¿Qué tiendas tienen menor facturación?" },
    { title: "Objetivo mensual", caption: "Distancia frente a la meta", question: "¿Cómo vamos respecto al objetivo mensual?" },
  ];
  async ngOnInit() { await this.load(); }
  async load() {
    this.loading.set(true); this.error.set("");
    try {
      const o = await this.api.get<Overview>("lumus");
      this.overview.set(o); this.profile = { ...o.profile };
    } catch (e) { this.error.set(errorMessage(e)); }
    finally { this.loading.set(false); }
  }
  async ask(text = this.question) {
    const q = text.trim();
    if (!q || this.busy() || !this.overview()) return;
    if (q.length > 600 || !this.from || !this.to || this.from > this.to) {
      this.error.set("Comprueba las fechas y que la consulta no supere 600 caracteres."); return;
    }
    this.busy.set(true); this.error.set("");
    try {
      const a = await this.api.create<Answer>("lumus/ask", { question: q, from: this.from, to: this.to });
      this.turns.update(t => [{ question: q, answer: a }, ...t].slice(0, 10));
      this.question = "";
    } catch (e) { this.error.set(errorMessage(e)); }
    finally { this.busy.set(false); }
  }
  async save() {
    if (this.saving()) return;
    this.saving.set(true); this.profileError.set(""); this.saved.set(false);
    try {
      const p = await this.api.save<Profile>("lumus/profile", this.profile);
      this.profile = { ...p };
      this.overview.update(o => o ? { ...o, profile: p } : o);
      this.saved.set(true);
    } catch (e) { this.profileError.set(errorMessage(e)); }
    finally { this.saving.set(false); }
  }
  modeLabel(mode: string) {
    return mode === "LOCAL_MODEL" ? "Modelo local" : mode === "RULES_FALLBACK" ? "Análisis guiado · respaldo" : "Análisis guiado";
  }
}
