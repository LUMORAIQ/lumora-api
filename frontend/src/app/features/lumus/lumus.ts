import { Component, OnInit, OnDestroy, inject, signal, ElementRef } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { RouterLink } from "@angular/router";
import { Api, errorMessage, localDate, subtractDays } from "../../core/api";

type Priority = "BALANCED" | "GROWTH" | "INVENTORY" | "TARGET";
type Risk = "CAUTIOUS" | "BALANCED" | "BOLD";
interface Directive { id: string; text: string; }
interface Profile { priority: Priority; risk: Risk; strategy: string; directives: Directive[]; }
interface Overview { profile: Profile; localConfigured: boolean; mode: "RULES"; company: string; executive: string; }
interface Answer {
  mode: "RULES" | "RULES_FALLBACK" | "LOCAL_MODEL";
  title: string; answer: string; actions: string[];
  evidence: { label: string; value: string; source: string }[];
  period: string; limitation: string;
}
interface Turn { question: string; answer: Answer; }
// Keep dictation on-device. Older implementations may send audio to a provider.
interface LocalRecognition {
  lang: string; processLocally?: boolean; continuous: boolean; interimResults: boolean;
  onresult: ((e: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: ((e: { error: string }) => void) | null; onend: (() => void) | null;
  start(): void; stop(): void; abort(): void;
}
@Component({
  selector: "app-lumus",
  imports: [FormsModule, RouterLink],
  styleUrl: "./lumus.css",
  templateUrl: "./lumus.html",
})
export class Lumus implements OnInit, OnDestroy {
  api = inject(Api);
  host = inject<ElementRef<HTMLElement>>(ElementRef);
  overview = signal<Overview | null>(null);
  loading = signal(true);
  busy = signal(false);
  saving = signal(false);
  error = signal("");
  profileError = signal("");
  saved = signal("");
  turns = signal<Turn[]>([]);
  listening = signal(false);
  speaking = signal(false);
  voiceStatus = signal("");
  private recognition: LocalRecognition | null = null;
  private destroyed = false;
  from = subtractDays(29);
  to = localDate();
  question = "";
  profile: Profile = { priority: "BALANCED", risk: "BALANCED", strategy: "", directives: [] };
  directiveDraft = "";
  editingId: string | null = null;
  readonly maxDirectives = 20;
  readonly priorities: Record<Priority, string> = { BALANCED: "Equilibrio operativo", GROWTH: "Crecimiento comercial", INVENTORY: "Inventario y disponibilidad", TARGET: "Cumplimiento de objetivos" };
  readonly risks: Record<Risk, string> = { CAUTIOUS: "Prudente", BALANCED: "Equilibrado", BOLD: "Explorador" };
  prompts = [
    { title: "Resumen de dirección", caption: "Qué merece tu atención hoy", question: "¿Qué priorizarías hoy?", icon: "◎" },
    { title: "Inventario y riesgos", caption: "Reposiciones y excesos de stock", question: "¿Qué riesgos de inventario detectas?", icon: "◇" },
    { title: "Rendimiento comercial", caption: "Compara tus tiendas", question: "¿Qué tiendas tienen menor facturación?", icon: "↑" },
    { title: "Objetivo mensual", caption: "Distancia frente a la meta", question: "¿Cómo vamos respecto al objetivo mensual?", icon: "▥" },
  ];
  async ngOnInit() { await this.load(); }
  ngOnDestroy() {
    this.destroyed = true;
    if (this.recognition) { this.recognition.onend = null; this.recognition.onerror = null; this.recognition.onresult = null; this.recognition.abort(); }
    this.stopVoice();
  }
  async load() {
    this.loading.set(true); this.error.set("");
    try {
      const o = await this.api.get<Overview>("lumus");
      this.overview.set(o); this.profile = { ...o.profile, directives: [...o.profile.directives] };
    } catch (e) { this.error.set(errorMessage(e)); }
    finally { this.loading.set(false); }
  }
  async ask(text = this.question) {
    const q = text.trim();
    if (!q || this.busy() || !this.overview()) return;
    if (q.length > 600 || !this.from || !this.to || this.from > this.to) {
      this.error.set("Comprueba las fechas y que la consulta no supere 600 caracteres."); return;
    }
    this.stopVoice();
    this.busy.set(true); this.error.set("");
    try {
      const recentQuestions = this.turns().slice(0, 4).reverse().map(t => t.question);
      const a = await this.api.create<Answer>("lumus/ask", { question: q, from: this.from, to: this.to, recentQuestions });
      this.turns.update(t => [{ question: q, answer: a }, ...t].slice(0, 10));
      this.question = "";
      setTimeout(() => { if (!this.destroyed) this.host.nativeElement.querySelector(".conversation")?.scrollIntoView({ behavior: "smooth", block: "nearest" }); }, 80);
    } catch (e) { this.error.set(errorMessage(e)); }
    finally { this.busy.set(false); }
  }
  async save(directives = this.profile.directives, message = "Criterio guardado.") {
    if (this.saving() || this.busy()) return false;
    this.saving.set(true); this.profileError.set(""); this.saved.set("");
    try {
      const p = await this.api.save<Profile>("lumus/profile", { ...this.profile, directives });
      this.profile = { ...p, directives: [...p.directives] };
      this.overview.update(o => o ? { ...o, profile: p } : o);
      this.saved.set(message);
      return true;
    } catch (e) { this.profileError.set(errorMessage(e)); return false; }
    finally { this.saving.set(false); }
  }
  async saveDirective() {
    const text = this.directiveDraft.trim();
    if (!text || text.length > 500 || (!this.editingId && this.profile.directives.length >= this.maxDirectives)) return;
    const id = this.editingId || (globalThis.crypto?.randomUUID?.() ?? Date.now().toString(36) + Math.random().toString(36).slice(2));
    const list = this.editingId ? this.profile.directives.map(d => d.id === id ? { id, text } : d) : [...this.profile.directives, { id, text }];
    if (list.reduce((sum, d) => sum + d.text.length, 0) > 5000) { this.profileError.set("Tu memoria admite 5000 caracteres en conjunto."); return; }
    if (await this.save(list, this.editingId ? "Preferencia actualizada." : "Preferencia añadida a tu memoria.")) this.cancelEdit();
  }
  editDirective(d: Directive) {
    this.editingId = d.id; this.directiveDraft = d.text; this.saved.set(""); this.profileError.set("");
    this.host.nativeElement.querySelector<HTMLTextAreaElement>("#directive")?.focus();
  }
  cancelEdit() { this.editingId = null; this.directiveDraft = ""; }
  async removeDirective(d: Directive) {
    if (await this.save(this.profile.directives.filter(p => p.id !== d.id), "Preferencia eliminada.")) {
      if (this.editingId === d.id) this.cancelEdit();
    }
  }
  clearConversation() { this.turns.set([]); this.stopVoice(); }
  modeLabel(mode: string) {
    return mode === "LOCAL_MODEL" ? "Modelo local" : mode === "RULES_FALLBACK" ? "Análisis guiado · respaldo" : "Análisis guiado";
  }
  dictate() {
    if (this.listening()) { this.recognition?.stop(); return; }
    this.stopVoice();
    const w = window as unknown as { SpeechRecognition?: new () => LocalRecognition; webkitSpeechRecognition?: new () => LocalRecognition };
    const Recognition = w.SpeechRecognition ?? w.webkitSpeechRecognition;
    if (!Recognition) { this.voiceStatus.set("Dictado local no disponible en este navegador. Puedes escribir tu consulta."); return; }
    const recognition = new Recognition();
    if (!("processLocally" in recognition)) { this.voiceStatus.set("El navegador no garantiza dictado local. Por privacidad, el micrófono permanece desactivado."); return; }
    try {
      recognition.processLocally = true; recognition.lang = "es-ES"; recognition.continuous = false; recognition.interimResults = false;
      recognition.onresult = e => {
        const transcript = Array.from(e.results).map(r => r[0].transcript).join(" ");
        this.question = (this.question + " " + transcript).trim().slice(0, 600);
        this.voiceStatus.set("Dictado listo. Revisa tu pregunta antes de enviarla.");
      };
      recognition.onerror = () => { this.listening.set(false); this.voiceStatus.set("No se pudo iniciar el dictado local. Comprueba los permisos y el paquete de idioma español sin conexión."); };
      recognition.onend = () => { this.listening.set(false); this.recognition = null; };
      this.recognition = recognition; recognition.start(); this.listening.set(true); this.voiceStatus.set("Escuchando en modo local…");
    } catch { this.recognition = null; this.listening.set(false); this.voiceStatus.set("Dictado local no disponible. Escribe tu pregunta."); }
  }
  speak(a: Answer) {
    if (this.speaking()) { this.stopVoice(); return; }
    if (!("speechSynthesis" in window)) { this.voiceStatus.set("Lectura en voz alta no disponible."); return; }
    const voice = speechSynthesis.getVoices().find(v => v.localService && v.lang.toLowerCase().startsWith("es"));
    if (!voice) { this.voiceStatus.set("No hay una voz española local disponible. Revisa las voces instaladas en tu sistema."); return; }
    const message = new SpeechSynthesisUtterance([a.title, a.answer, ...a.actions].join(". "));
    message.voice = voice; message.lang = voice.lang; message.rate = 0.96;
    message.onend = () => this.speaking.set(false);
    message.onerror = () => { this.speaking.set(false); this.voiceStatus.set("No se pudo reproducir la voz local."); };
    this.speaking.set(true); this.voiceStatus.set("Reproduciendo mediante una voz del dispositivo.");
    speechSynthesis.speak(message);
  }
  stopVoice() {
    if (this.speaking() && "speechSynthesis" in window) speechSynthesis.cancel();
    this.speaking.set(false);
  }
}
