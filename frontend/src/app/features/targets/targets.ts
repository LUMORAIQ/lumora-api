import { Component, inject, signal, OnInit } from "@angular/core";
import {
  FormGroup,
  FormControl,
  ReactiveFormsModule,
  Validators,
} from "@angular/forms";
import { Api, Auth, euro, errorMessage, localDate, Snapshot } from "../../core/api";
@Component({
  selector: "app-targets",
  imports: [ReactiveFormsModule],
  template: `
    <header class="page-header">
      <div>
        <p class="eyebrow dark">VISIÓN EJECUTIVA</p>
        <h1>Objetivos KPI</h1>
        <p class="muted">
          Define la meta mensual de facturación y sigue su cumplimiento.
        </p>
      </div>
    </header>
    <div class="dashboard-grid">
      <section class="card target-editor">
        <div class="card-heading">
          <div>
            <h2>Objetivo de facturación</h2>
            <p>Meta de empresa · EUR, impuestos incluidos</p>
          </div>
          <span class="kpi-icon blue">◎</span>
        </div>
        <form [formGroup]="form" (ngSubmit)="save()">
          <label
            >Mes de referencia<input
              type="month"
              formControlName="period"
              (change)="load()" /></label
          ><label
            >Objetivo mensual (€)<input
              type="number"
              min="0.01"
              step="0.01"
              formControlName="revenueGoal"
              [readonly]="!auth.canWrite() || loading()"
          /></label>
          @if (error()) {
            <p class="error" role="alert">{{ error() }}</p>
          }
          @if (success()) {
            <p class="success" role="status">{{ success() }}</p>
          }
          @if (auth.canWrite()) {
            <button class="primary" [disabled]="form.invalid || saving() || loading()">
              {{ saving() ? "Guardando…" : "Guardar objetivo" }}
            </button>
          }
        </form>
      </section>
      <section class="card target-card">
        <div class="card-heading">
          <div>
            <h2>Seguimiento del mes</h2>
            <p>{{ form.controls.period.value }}</p>
          </div>
        </div>
        @if (data(); as d) {
          <div class="target-values">
            <div>
              <span>Facturación registrada</span
              ><strong>{{ money(d.monthRevenue) }}</strong>
            </div>
            <div>
              <span>Objetivo</span
              ><strong>{{
                d.monthlyGoal ? money(d.monthlyGoal) : "Sin definir"
              }}</strong>
            </div>
          </div>
          @if (d.monthlyGoal) {
            <div class="target-progress">
              <i [style.width.%]="percent(d)"></i>
            </div>
            <p>
              {{ ((d.monthRevenue / d.monthlyGoal) * 100).toFixed(1) }}% del
              objetivo
            </p>
          }
        } @else {
          <p class="muted">Selecciona un mes para consultar los indicadores.</p>
        }
      </section>
    </div>
  `,
})
export class Targets implements OnInit {
  api = inject(Api);
  auth = inject(Auth);
  error = signal("");
  success = signal("");
  saving = signal(false);
  loading = signal(false);
  private generation = 0;
  data = signal<Snapshot | null>(null);
  money = euro;
  form = new FormGroup({
    period: new FormControl(localDate().slice(0, 7), {
      nonNullable: true,
      validators: Validators.required,
    }),
    revenueGoal: new FormControl(0, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(0.01)],
    }),
  });
  async ngOnInit() {
    await this.load();
  }
  async load() {
    const month = this.form.controls.period.value;
    if (!month) return;
    const generation = ++this.generation;
    this.loading.set(true);
    this.error.set("");
    this.data.set(null);
    try {
      const [y, m] = month.split("-").map(Number);
      const end =
        month === localDate().slice(0, 7)
          ? localDate()
          : localDate(new Date(y, m, 0));
      const d = await this.api.dashboard(month + "-01", end, "");
      if (generation !== this.generation) return;
      this.data.set(d);
      this.form.controls.revenueGoal.setValue(d.monthlyGoal ?? 0);
    } catch (e) {
      if (generation === this.generation) this.error.set(errorMessage(e));
    } finally {
      if (generation === this.generation) this.loading.set(false);
    }
  }
  percent(d: Snapshot) {
    return Math.min(
      100,
      d.monthlyGoal ? (d.monthRevenue / d.monthlyGoal) * 100 : 0,
    );
  }
  async save() {
    if (this.form.invalid || !this.auth.canWrite() || this.loading()) return;
    this.saving.set(true);
    this.success.set("");
    this.error.set("");
    try {
      await this.api.save("kpis", this.form.getRawValue());
      this.success.set("Objetivo guardado.");
      await this.load();
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.saving.set(false);
    }
  }
}
