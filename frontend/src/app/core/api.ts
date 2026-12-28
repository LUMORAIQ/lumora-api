import { Injectable, inject, signal, computed } from "@angular/core";
import {
  HttpClient,
  HttpErrorResponse,
  HttpInterceptorFn,
} from "@angular/common/http";
import { Router, CanActivateFn } from "@angular/router";
import { firstValueFrom, catchError, throwError } from "rxjs";

export interface Session {
  token: string;
  email: string;
  role: "ADMIN" | "MANAGER" | "VIEWER";
  companyId: number;
  firstName: string;
  lastName: string;
}
export interface DataRow {
  id: number;
  [key: string]: unknown;
}
export interface Store extends DataRow {
  name: string;
  city: string;
  active: boolean;
}
export interface Product extends DataRow {
  sku: string;
  name: string;
  unitPrice: number;
}
export interface SaleLine {
  productId: number;
  productName?: string;
  quantity: number;
  unitPrice: number;
  discount: number;
  tax: number;
  total?: number;
}
export interface SaleInput {
  saleDate: string;
  saleType: "POS" | "ECOMMERCE";
  paymentMethod: string;
  storeId: number;
  items: SaleLine[];
}
export interface Sale extends SaleInput, DataRow {
  subtotal: number;
  tax: number;
  total: number;
}
export interface Snapshot {
  from: string;
  to: string;
  metrics: {
    revenue: number;
    previousRevenue: number;
    transactions: number;
    previousTransactions: number;
    averageTicket: number;
    previousAverageTicket: number;
    activeStores: number;
    lowStock: number;
    excessStock: number;
  };
  daily: { date: string; revenue: number; transactions: number }[];
  stores: { id: number; name: string; revenue: number; transactions: number }[];
  alerts: {
    id: number;
    store: string;
    product: string;
    quantity: number;
    minimum: number;
    maximum: number;
    status: string;
  }[];
  monthlyGoal: number | null;
  monthRevenue: number;
  targetPeriod: string;
  recommendations: string[];
}
const SESSION_KEY = "lumora.session.v1";
function readSession(): Session | null {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const session = JSON.parse(raw) as Session;
    const payload = JSON.parse(
      atob(session.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")),
    );
    if (payload.exp * 1000 <= Date.now()) return null;
    return session;
  } catch {
    return null;
  }
}
@Injectable({ providedIn: "root" })
export class Auth {
  private http = inject(HttpClient);
  private router = inject(Router);
  session = signal<Session | null>(readSession());
  canWrite = computed(
    () =>
      this.session()?.role === "ADMIN" || this.session()?.role === "MANAGER",
  );
  isAdmin = computed(() => this.session()?.role === "ADMIN");
  async login(email: string, password: string) {
    const session = await firstValueFrom(
      this.http.post<Session>("/api/auth/login", { email, password }),
    );
    this.session.set(session);
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
  }
  logout() {
    this.session.set(null);
    sessionStorage.removeItem(SESSION_KEY);
    void this.router.navigateByUrl("/login");
  }
}
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(Auth),
    session = auth.session();
  const api = req.url.startsWith("/api/") && !req.url.startsWith("/api/auth/");
  const request =
    api && session
      ? req.clone({ setHeaders: { Authorization: "Bearer " + session.token } })
      : req;
  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (api && error.status === 401) auth.logout();
      return throwError(() => error);
    }),
  );
};
export const signedIn: CanActivateFn = () =>
  inject(Auth).session() ? true : inject(Router).createUrlTree(["/login"]);
export const administrator: CanActivateFn = () =>
  inject(Auth).isAdmin() ? true : inject(Router).createUrlTree(["/dashboard"]);

@Injectable({ providedIn: "root" })
export class Api {
  private http = inject(HttpClient);
  list<T = DataRow>(resource: string) {
    return firstValueFrom(this.http.get<T[]>("/api/" + resource));
  }
  get<T>(resource: string) {
    return firstValueFrom(this.http.get<T>("/api/" + resource));
  }
  create<T>(resource: string, data: unknown) {
    return firstValueFrom(this.http.post<T>("/api/" + resource, data));
  }
  save<T>(resource: string, data: unknown, id?: number) {
    return id === undefined
      ? firstValueFrom(this.http.put<T>("/api/" + resource, data))
      : firstValueFrom(this.http.put<T>("/api/" + resource + "/" + id, data));
  }
  remove(resource: string, id: number) {
    return firstValueFrom(this.http.delete("/api/" + resource + "/" + id));
  }
  dashboard(from: string, to: string, store: string) {
    return this.get<Snapshot>(
      "dashboard?" +
        new URLSearchParams({ from, to, ...(store ? { storeId: store } : {}) }),
    );
  }
}
export function errorMessage(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0)
      return "No hay conexión con el servidor. Comprueba que la API está iniciada.";
    if (e.status === 401) return "Credenciales incorrectas o sesión caducada.";
    if (e.status === 403) return "No tienes permiso para realizar esta acción.";
    if (Array.isArray(e.error?.errors)) return e.error.errors.join(" · ");
    return typeof e.error?.detail === "string"
      ? e.error.detail
      : e.status === 404
        ? "No se encontró el recurso."
        : e.status === 409
          ? "Registro duplicado o vinculado a otros datos."
          : "No se pudo completar la operación (" + e.status + ").";
  }
  return e instanceof Error ? e.message : "Ha ocurrido un error inesperado.";
}
export function localDate(date = new Date()): string {
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}
export function subtractDays(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() - days);
  return localDate(date);
}
export const euro = (n: number) =>
  new Intl.NumberFormat("es-ES", {
    style: "currency",
    currency: "EUR",
    maximumFractionDigits: 2,
  }).format(n);
export const number = (n: number) =>
  new Intl.NumberFormat("es-ES", { maximumFractionDigits: 1 }).format(n);
export function exportCsv(name: string, rows: unknown[][]) {
  const cell = (x: unknown) => {
    let value = String(x ?? "");
    if (typeof x === "string" && /^[=+\-@\t\r\n]/.test(value.trimStart()))
      value = "'" + value;
    return '"' + value.replace(/"/g, '""') + '"';
  };
  const blob = new Blob(
    ["\ufeff" + rows.map((r) => r.map(cell).join(";")).join("\r\n")],
    { type: "text/csv;charset=utf-8" },
  );
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = name + ".csv";
  a.click();
  URL.revokeObjectURL(url);
}
