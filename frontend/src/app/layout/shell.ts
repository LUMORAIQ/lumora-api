import { Component, inject, signal, OnInit } from "@angular/core";
import {
  RouterOutlet,
  RouterLink,
  RouterLinkActive,
  Router,
  NavigationEnd,
} from "@angular/router";
import { Api, Auth, DataRow, localDate } from "../core/api";
import { DatePipe } from "@angular/common";
@Component({
  selector: "app-shell",
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  template: ` <div class="workspace" [class.mobile-open]="menuOpen()">
    @if (menuOpen()) {
      <button
        aria-label="Cerrar menú"
        class="mobile-overlay"
        (click)="menuOpen.set(false)"
      ></button>
    }
    <aside class="sidebar">
      <a class="wordmark side-brand" routerLink="/dashboard"
        ><span class="brand-mark"><i></i><i></i><i></i></span>
        <div>LUMORA<span>IQ</span><small>DECISION INTELLIGENCE</small></div></a
      >
      <div class="company-switch">
        <span class="company-icon">{{
          company().slice(0, 2).toUpperCase()
        }}</span>
        <div>
          <strong>{{ company() }}</strong
          ><small>Espacio de trabajo</small>
        </div>
      </div>
      <nav aria-label="Navegación principal">
        @for (group of groups; track group.label) {
          <div class="nav-group">
            <p>{{ group.label }}</p>
            @for (link of group.links; track link.path) {
              @if (!link.admin || auth.isAdmin()) {
                <a
                  [routerLink]="link.path"
                  routerLinkActive="active"
                  (click)="menuOpen.set(false)"
                  ><span class="nav-icon">{{ link.icon }}</span
                  >{{ link.label }}</a
                >
              }
            }
          </div>
        }
      </nav>
      <div class="sidebar-bottom">
        <span class="live-dot"></span> Conectado a LUMORA
        <small>v0.3 · Portfolio</small>
      </div>
    </aside>
    <div class="main-shell">
      <header class="topbar">
        <div class="topbar-left">
          <button
            class="icon-button mobile-toggle"
            aria-label="Abrir menú"
            [attr.aria-expanded]="menuOpen()"
            (click)="menuOpen.update((v) => !v)"
          >
            ☰</button
          ><span class="breadcrumb"
            >Espacio de trabajo <span> / </span>
            <strong>{{ title() }}</strong></span
          >
        </div>
        <div class="topbar-right">
          <span class="today">{{ today | date: "dd/MM/yyyy" }}</span
          ><span class="top-divider"></span>
          <div class="profile">
            <span class="avatar">{{ initials() }}</span>
            <div>
              <strong
                >{{ auth.session()?.firstName }}
                {{ auth.session()?.lastName }}</strong
              ><small>{{ roleLabel() }}</small>
            </div>
          </div>
          <button
            class="icon-button logout"
            title="Cerrar sesión"
            aria-label="Cerrar sesión"
            (click)="auth.logout()"
          >
            ⎋
          </button>
        </div>
      </header>
      <main class="content"><router-outlet /></main>
    </div>
  </div>`,
})
export class Shell implements OnInit {
  auth = inject(Auth);
  api = inject(Api);
  router = inject(Router);
  company = signal("LUMORA");
  menuOpen = signal(false);
  title = signal("Inicio");
  today = localDate();
  groups = [
    {
      label: "VISIÓN EJECUTIVA",
      links: [
        { path: "/dashboard", label: "Dashboard", icon: "◫" },
        { path: "/lumus", label: "LUMUS · Copiloto", icon: "✦" },
        { path: "/reports", label: "Informe ejecutivo", icon: "▤" },
        { path: "/targets", label: "Objetivos KPI", icon: "◎" },
      ],
    },
    {
      label: "OPERACIONES",
      links: [
        { path: "/sales", label: "Ventas", icon: "↗" },
        { path: "/inventory", label: "Inventario", icon: "▥" },
        { path: "/movements", label: "Movimientos", icon: "⇄" },
        { path: "/products", label: "Productos", icon: "◇" },
        { path: "/stores", label: "Tiendas", icon: "⌂" },
        { path: "/suppliers", label: "Proveedores", icon: "▱" },
      ],
    },
    {
      label: "ADMINISTRACIÓN",
      links: [
        { path: "/companies", label: "Empresa", icon: "▦" },
        { path: "/departments", label: "Departamentos", icon: "◉" },
        { path: "/users", label: "Usuarios", icon: "♙", admin: true },
        { path: "/roles", label: "Roles", icon: "◈" },
      ],
    },
  ];
  async ngOnInit() {
    this.updateTitle();
    this.router.events.subscribe((e) => {
      if (e instanceof NavigationEnd) this.updateTitle();
    });
    try {
      const rows = await this.api.list<DataRow>("companies");
      if (rows.length) this.company.set(String(rows[0].name));
    } catch {
      /* API error is shown on page */
    }
  }
  updateTitle() {
    this.title.set(
      this.groups
        .flatMap((g) => g.links)
        .find((l) => l.path === this.router.url.split("?")[0])?.label ??
        "Inicio",
    );
  }
  initials() {
    const s = this.auth.session();
    return ((s?.firstName[0] ?? "L") + (s?.lastName[0] ?? "Q")).toUpperCase();
  }
  roleLabel() {
    return (
      { ADMIN: "Administrador", MANAGER: "Gestor", VIEWER: "Consulta" } as const
    )[this.auth.session()?.role ?? "VIEWER"];
  }
}
