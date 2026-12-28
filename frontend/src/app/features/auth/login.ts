import { Component, inject, signal } from "@angular/core";
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from "@angular/forms";
import { Router } from "@angular/router";
import { Auth, errorMessage } from "../../core/api";
@Component({
  selector: "app-login",
  imports: [ReactiveFormsModule],
  template: ` <div class="login-layout">
    <section class="login-story">
      <div class="wordmark">
        <span class="brand-mark"><i></i><i></i><i></i></span>
        <div>LUMORA<span>IQ</span><small>DECISION INTELLIGENCE</small></div>
      </div>
      <div class="story-content">
        <p class="eyebrow">INTELIGENCIA EMPRESARIAL</p>
        <h1>
          Los datos claros.<br />Las decisiones,<br /><em>más inteligentes.</em>
        </h1>
        <p>
          Un espacio para entender el rendimiento de tu empresa, identificar
          riesgos y transformar información en acción.
        </p>
        <div class="login-visual">
          <div class="visual-head">
            <span>Visión de negocio</span><span class="visual-dot"></span>
          </div>
          <div class="visual-grid">
            <div><small>Ventas</small><strong>↗</strong></div>
            <div><small>Objetivos</small><strong>◎</strong></div>
            <div><small>Inventario</small><strong>▥</strong></div>
          </div>
          <div class="visual-bars">
            @for (h of bars; track $index) {
              <i [style.height.%]="h"></i>
            }
          </div>
        </div>
      </div>
      <small class="story-foot">LUMORAIQ · Francella Rojas Castillo</small>
    </section>
    <section class="login-form">
      <div class="login-box">
        <p class="eyebrow dark">ACCESO A TU ESPACIO DE TRABAJO</p>
        <h2>Bienvenido a LUMORA</h2>
        <p class="muted">Inicia sesión con tu cuenta de empresa.</p>
        <form [formGroup]="form" (ngSubmit)="submit()">
          <label for="email">Correo electrónico</label
          ><input
            id="email"
            type="email"
            formControlName="email"
            placeholder="tu@empresa.com"
            autocomplete="username"
          />
          <label for="password">Contraseña</label>
          <div class="password-field">
            <input
              id="password"
              [type]="visible() ? 'text' : 'password'"
              formControlName="password"
              placeholder="Tu contraseña"
              autocomplete="current-password"
            /><button
              type="button"
              class="link-button"
              (click)="visible.update((v) => !v)"
            >
              {{ visible() ? "Ocultar" : "Ver" }}
            </button>
          </div>
          @if (error()) {
            <p role="alert" class="error">{{ error() }}</p>
          }
          <button
            class="primary wide"
            type="submit"
            [disabled]="loading() || form.invalid"
          >
            {{ loading() ? "Accediendo…" : "Iniciar sesión" }} <span>→</span>
          </button>
        </form>
        <div class="demo-hint">
          <strong>Explorar el portfolio</strong>
          <p>
            Si has iniciado el perfil demo, puedes usar una cuenta de ejemplo
            con datos ficticios.
          </p>
          <button class="secondary wide" (click)="useDemo()">
            Usar credenciales de demostración
          </button>
        </div>
      </div>
    </section>
  </div>`,
})
export class Login {
  auth = inject(Auth);
  router = inject(Router);
  loading = signal(false);
  error = signal("");
  visible = signal(false);
  bars = [27, 38, 33, 48, 42, 61, 55, 78, 59, 86, 79, 98];
  form = new FormGroup({
    email: new FormControl("", {
      nonNullable: true,
      validators: [Validators.required, Validators.email],
    }),
    password: new FormControl("", {
      nonNullable: true,
      validators: Validators.required,
    }),
  });
  useDemo() {
    this.form.setValue({
      email: "demo@lumora.local",
      password: "LumoraDemo2026!",
    });
  }
  async submit() {
    if (this.form.invalid || this.loading()) return;
    this.loading.set(true);
    this.error.set("");
    try {
      const { email, password } = this.form.getRawValue();
      await this.auth.login(email, password);
      await this.router.navigateByUrl("/dashboard");
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.loading.set(false);
    }
  }
}
