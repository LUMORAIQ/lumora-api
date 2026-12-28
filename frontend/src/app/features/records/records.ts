import {
  Component,
  inject,
  signal,
  computed,
  OnInit,
  OnDestroy,
} from "@angular/core";
import { ActivatedRoute } from "@angular/router";
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from "@angular/forms";
import { Subscription } from "rxjs";
import { Api, Auth, DataRow, errorMessage, exportCsv, euro } from "../../core/api";

type Field = {
  key: string;
  label: string;
  type?:
    | "text"
    | "number"
    | "email"
    | "password"
    | "boolean"
    | "select"
    | "relation";
  required?: boolean;
  max?: number;
  choices?: [string, string][];
  relation?: string;
  minimum?: number;
  step?: string;
};
type Config = {
  title: string;
  singular: string;
  description: string;
  fields: Field[];
  columns: string[];
  admin?: boolean;
  readonly?: boolean;
  single?: boolean;
};
const field = (
  key: string,
  label: string,
  required = true,
  max = 150,
): Field => ({ key, label, required, max });
const bool = (key = "active", label = "Activo"): Field => ({
  key,
  label,
  type: "boolean",
  required: true,
});
const relation = (key: string, label: string, resource: string): Field => ({
  key,
  label,
  type: "relation",
  relation: resource,
  required: true,
});
const qty = (key: string, label: string): Field => ({
  key,
  label,
  type: "number",
  required: true,
  minimum: 0,
  step: "1",
});
export const configs: Record<string, Config> = {
  stores: {
    title: "Tiendas",
    singular: "tienda",
    description: "Administra los puntos de venta de tu empresa.",
    fields: [
      field("name", "Nombre", true, 100),
      field("city", "Ciudad", true, 100),
      field("country", "País", true, 100),
      field("address", "Dirección", false),
      bool(),
    ],
    columns: ["name", "city", "country", "active"],
  },
  suppliers: {
    title: "Proveedores",
    singular: "proveedor",
    description: "Gestiona tu red de abastecimiento.",
    fields: [
      field("name", "Nombre"),
      field("contactName", "Contacto", false, 100),
      { key: "email", label: "Correo electrónico", type: "email", max: 150 },
      field("phone", "Teléfono", false, 20),
      field("country", "País", false, 100),
      bool(),
    ],
    columns: ["name", "contactName", "email", "country", "active"],
  },
  products: {
    title: "Productos",
    singular: "producto",
    description: "Catálogo comercial y precios unitarios.",
    fields: [
      field("sku", "SKU", true, 50),
      field("name", "Nombre"),
      field("category", "Categoría", false, 100),
      field("description", "Descripción", false, 500),
      {
        key: "unitPrice",
        label: "Precio unitario (€)",
        type: "number",
        required: true,
        minimum: 0,
        step: "0.01",
      },
      relation("supplierId", "Proveedor", "suppliers"),
      {
        key: "status",
        label: "Estado",
        type: "select",
        choices: [
          ["ACTIVE", "Activo"],
          ["INACTIVE", "Inactivo"],
        ],
        required: true,
      },
    ],
    columns: ["sku", "name", "category", "supplierId", "unitPrice", "status"],
  },
  inventory: {
    title: "Inventario",
    singular: "registro de stock",
    description:
      "Controla la disponibilidad y los límites por tienda y producto.",
    fields: [
      relation("storeId", "Tienda", "stores"),
      relation("productId", "Producto", "products"),
      qty("quantity", "Stock actual"),
      qty("minimumStock", "Stock mínimo"),
      qty("maximumStock", "Stock máximo"),
      field("reason", "Motivo del ajuste (opcional)", false, 250),
    ],
    columns: [
      "storeId",
      "productId",
      "quantity",
      "minimumStock",
      "maximumStock",
      "status",
    ],
  },
  "inventory/movements": {
    title: "Movimientos de inventario",
    singular: "movimiento",
    description: "Historial de entradas, salidas, saldos iniciales y bajas de existencias.",
    fields: [
      field("occurredAt", "Fecha"),
      field("store", "Tienda"),
      field("product", "Producto"),
      field("movementType", "Tipo"),
      field("previousQuantity", "Anterior"),
      field("currentQuantity", "Actual"),
      field("delta", "Variación"),
      field("reason", "Motivo"),
      field("actor", "Usuario"),
    ],
    columns: ["occurredAt", "store", "product", "movementType", "previousQuantity", "currentQuantity", "delta", "reason"],
    readonly: true,
  },
  companies: {
    title: "Empresa",
    singular: "empresa",
    description: "Información y configuración de tu organización.",
    fields: [
      field("name", "Nombre comercial", true, 100),
      field("legalName", "Razón social"),
      field("taxId", "Identificación fiscal", true, 30),
      field("industry", "Sector", false, 100),
      field("country", "País", false, 100),
    ],
    columns: ["name", "legalName", "taxId", "industry", "country"],
    admin: true,
    single: true,
  },
  departments: {
    title: "Departamentos",
    singular: "departamento",
    description: "Estructura organizativa de la empresa.",
    fields: [
      field("name", "Nombre", true, 100),
      field("description", "Descripción", false, 255),
      field("costCenter", "Centro de coste", false, 50),
      bool(),
    ],
    columns: ["name", "description", "costCenter", "active"],
    admin: true,
  },
  users: {
    title: "Usuarios",
    singular: "usuario",
    description: "Gestiona los accesos del equipo y sus roles.",
    fields: [
      field("firstName", "Nombre", true, 100),
      field("lastName", "Apellidos", true, 100),
      {
        key: "email",
        label: "Correo electrónico",
        type: "email",
        required: true,
        max: 150,
      },
      {
        key: "password",
        label: "Contraseña (dejar vacía al editar)",
        type: "password",
        max: 72,
      },
      relation("departmentId", "Departamento", "departments"),
      relation("roleId", "Rol", "roles"),
      bool(),
    ],
    columns: [
      "firstName",
      "lastName",
      "email",
      "departmentId",
      "roleId",
      "active",
    ],
    admin: true,
  },
  roles: {
    title: "Roles",
    singular: "rol",
    description: "Permisos definidos y administrados por la plataforma.",
    fields: [
      field("name", "Nombre"),
      field("description", "Descripción", false, 255),
      field("permissions", "Permisos", false, 100),
      bool(),
    ],
    columns: ["name", "description", "permissions", "active"],
    readonly: true,
  },
};
@Component({
  selector: "app-records",
  imports: [ReactiveFormsModule],
  template: `
    <header class="page-header">
      <div>
        <p class="eyebrow dark">GESTIÓN EMPRESARIAL</p>
        <h1>{{ config().title }}</h1>
        <p class="muted">{{ config().description }}</p>
      </div>
      <div class="header-actions">
        <button
          class="secondary"
          [disabled]="!rows().length"
          (click)="exportData()"
        >
          ↓ Exportar CSV
        </button>
        @if (canWrite() && !config().single) {
          <button class="primary" [disabled]="loading()" (click)="open()">
            ＋ {{ config().singular.endsWith("a") ? "Nueva" : "Nuevo" }}
            {{ config().singular }}
          </button>
        }
      </div>
    </header>
    @if (error()) {
      <p role="alert" class="error">
        {{ error() }}
        <button class="link-button" (click)="load()">Reintentar</button>
      </p>
    }
    @if (success()) {
      <p role="status" class="success">{{ success() }}</p>
    }
    <section class="card record-card">
      <div class="record-toolbar">
        <div>
          <h2>
            {{ config().title }} <span class="count">{{ rows().length }}</span>
          </h2>
          <p>{{ filtered().length }} registros encontrados</p>
        </div>
        <div class="search-wrap">
          <span>⌕</span
          ><input
            aria-label="Buscar registros"
            placeholder="Buscar…"
            [value]="query()"
            (input)="search($event)"
          />
        </div>
        <button
          class="secondary compact"
          (click)="load()"
          [disabled]="loading()"
        >
          ↻
        </button>
      </div>
      @if (loading()) {
        <div class="loading-panel">
          <span class="spinner"></span> Cargando registros…
        </div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                @for (col of config().columns; track col) {
                  <th>{{ label(col) }}</th>
                }
                <th class="align-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (row of visible(); track row.id) {
                <tr>
                  @for (col of config().columns; track col) {
                    <td>
                      @if (col === "status" || col === "active") {
                        <span
                          class="status"
                          [class.bad]="
                            row[col] === 'LOW' ||
                            row[col] === false ||
                            row[col] === 'INACTIVE'
                          "
                          [class.warning]="row[col] === 'EXCESS'"
                          >{{ display(row, col) }}</span
                        >
                      } @else if (col === config().columns[0]) {
                        <strong>{{ display(row, col) }}</strong>
                      } @else {
                        {{ display(row, col) }}
                      }
                    </td>
                  }
                  <td class="align-right">
                    <div class="row-actions">
                      <button
                        class="secondary compact"
                        (click)="open(row, !canWrite())"
                      >
                        {{ canWrite() ? "Editar" : "Ver" }}
                      </button>
                      @if (canWrite() && !config().single) {
                        <button
                          class="icon-button danger"
                          title="Eliminar registro"
                          aria-label="Eliminar registro"
                          (click)="confirmDelete.set(row)"
                        >
                          ×
                        </button>
                      }
                    </div>
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td
                    [attr.colspan]="config().columns.length + 1"
                    class="empty"
                  >
                    {{
                      query()
                        ? "No se encontraron resultados."
                        : "Aún no hay registros."
                    }}
                    @if (canWrite() && !config().single && !query()) {
                      <button class="link-button" (click)="open()">
                        Crear el primero
                      </button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="pagination">
          <span
            >{{ filtered().length ? (page() - 1) * pageSize + 1 : 0 }} –
            {{ Math.min(page() * pageSize, filtered().length) }} de
            {{ filtered().length }}</span
          >
          <div>
            <button
              class="secondary compact"
              [disabled]="page() <= 1"
              (click)="page.update((p) => p - 1)"
            >
              ← Anterior</button
            ><span>{{ page() }} / {{ pages() }}</span
            ><button
              class="secondary compact"
              [disabled]="page() >= pages()"
              (click)="page.update((p) => p + 1)"
            >
              Siguiente →
            </button>
          </div>
        </div>
      }
    </section>
    @if (editor()) {
      <div class="modal-backdrop" (click)="close()">
        <section
          class="modal"
          role="dialog"
          aria-modal="true"
          aria-labelledby="editor-title"
          (click)="$event.stopPropagation()"
        >
          <div class="modal-head">
            <div>
              <h2 id="editor-title">
                {{
                  readOnly() ? "Detalle de" : editingId() ? "Editar" : "Crear"
                }}
                {{ config().singular }}
              </h2>
              <p>
                {{
                  readOnly()
                    ? "Información del registro"
                    : "Completa los campos del formulario."
                }}
              </p>
            </div>
            <button class="icon-button" aria-label="Cerrar" (click)="close()">
              ×
            </button>
          </div>
          <form [formGroup]="form" (ngSubmit)="save()">
            <div class="form-grid">
              @for (f of config().fields; track f.key) {
                @if (!((f.type === "password" || (resource() === "inventory" && f.key === "reason")) && readOnly())) {
                  <label [for]="f.key"
                    >{{ f.label }}
                    @if (f.required) {
                      <span class="required">*</span>
                    }
                    @if (f.type === "boolean") {
                      <select [id]="f.key" [formControlName]="f.key">
                        <option [ngValue]="true">Activo</option>
                        <option [ngValue]="false">Inactivo</option>
                      </select>
                    } @else if (f.type === "select") {
                      <select [id]="f.key" [formControlName]="f.key">
                        <option value="">Seleccionar</option>
                        @for (option of f.choices; track option[0]) {
                          <option [value]="option[0]">{{ option[1] }}</option>
                        }
                      </select>
                    } @else if (f.type === "relation") {
                      <select [id]="f.key" [formControlName]="f.key">
                        <option [ngValue]="null">Seleccionar</option>
                        @for (r of options()[f.relation!]; track r.id) {
                          <option [ngValue]="r.id">{{ r.name }}</option>
                        }
                      </select>
                    } @else {
                      <input
                        [id]="f.key"
                        [type]="f.type ?? 'text'"
                        [formControlName]="f.key"
                        [attr.min]="f.minimum ?? null"
                        [attr.step]="f.step ?? null"
                        [attr.maxlength]="f.max ?? null"
                        [attr.autocomplete]="
                          f.type === 'password' ? 'new-password' : null
                        "
                      />
                    }
                    @if (form.get(f.key)?.touched && form.get(f.key)?.invalid) {
                      <small class="field-error">Revisa este campo.</small>
                    }
                  </label>
                }
              }
            </div>
            @if (formError()) {
              <p role="alert" class="error">{{ formError() }}</p>
            }
            <div class="modal-actions">
              <button type="button" class="secondary" (click)="close()">
                {{ readOnly() ? "Cerrar" : "Cancelar" }}
              </button>
              @if (!readOnly()) {
                <button
                  type="submit"
                  class="primary"
                  [disabled]="saving() || form.invalid"
                >
                  {{ saving() ? "Guardando…" : "Guardar cambios" }}
                </button>
              }
            </div>
          </form>
        </section>
      </div>
    }
    @if (confirmDelete(); as row) {
      <div class="modal-backdrop">
        <section class="modal small-modal" role="alertdialog" aria-modal="true">
          <div class="modal-head">
            <h2>¿Eliminar {{ config().singular }}?</h2>
          </div>
          <p>
            Esta operación elimina el registro de forma permanente. Si tiene
            datos vinculados, el servidor puede rechazarla.
          </p>
          @if (formError()) {
            <p class="error">{{ formError() }}</p>
          }
          <div class="modal-actions">
            <button
              class="secondary"
              (click)="confirmDelete.set(null); formError.set('')"
            >
              Cancelar</button
            ><button
              class="destructive"
              [disabled]="saving()"
              (click)="remove(row.id)"
            >
              {{ saving() ? "Eliminando…" : "Eliminar" }}
            </button>
          </div>
        </section>
      </div>
    }
  `,
})
export class Records implements OnInit, OnDestroy {
  api = inject(Api);
  auth = inject(Auth);
  route = inject(ActivatedRoute);
  resource = signal("stores");
  config = computed(() => configs[this.resource()]);
  rows = signal<DataRow[]>([]);
  options = signal<Record<string, DataRow[]>>({});
  query = signal("");
  page = signal(1);
  pageSize = 12;
  Math = Math;
  loading = signal(false);
  saving = signal(false);
  error = signal("");
  success = signal("");
  formError = signal("");
  editor = signal(false);
  editingId = signal<number | null>(null);
  readOnly = signal(false);
  confirmDelete = signal<DataRow | null>(null);
  form = new FormGroup<Record<string, FormControl>>({});
  subscription?: Subscription;
  generation = 0;
  canWrite = computed(
    () =>
      !this.config().readonly &&
      this.auth.canWrite() &&
      (!this.config().admin || this.auth.isAdmin()),
  );
  filtered = computed(() =>
    this.rows().filter((row) =>
      this.config().columns.some((key) =>
        this.display(row, key)
          .toLocaleLowerCase()
          .includes(this.query().toLocaleLowerCase().trim()),
      ),
    ),
  );
  pages = computed(() =>
    Math.max(1, Math.ceil(this.filtered().length / this.pageSize)),
  );
  visible = computed(() =>
    this.filtered().slice(
      (this.page() - 1) * this.pageSize,
      this.page() * this.pageSize,
    ),
  );
  ngOnInit() {
    this.subscription = this.route.data.subscribe((d) => {
      this.resource.set(d["resource"]);
      this.query.set("");
      this.editor.set(false);
      this.confirmDelete.set(null);
      this.success.set("");
      void this.load();
    });
  }
  ngOnDestroy() {
    this.subscription?.unsubscribe();
    this.generation++;
  }
  async load() {
    const generation = ++this.generation,
      resource = this.resource(),
      fields = this.config().fields;
    this.loading.set(true);
    this.error.set("");
    try {
      const [rows, opts] = await Promise.all([
        this.api.list(resource),
        Promise.all(
          [
            ...new Set(
              fields.filter((f) => f.relation).map((f) => f.relation!),
            ),
          ].map(async (rel) => [rel, await this.api.list(rel)] as const),
        ),
      ]);
      if (generation === this.generation) {
        this.rows.set(rows);
        this.options.set(Object.fromEntries(opts));
        this.page.set(1);
      }
    } catch (e) {
      if (generation === this.generation) {
        this.rows.set([]);
        this.error.set(errorMessage(e));
      }
    } finally {
      if (generation === this.generation) this.loading.set(false);
    }
  }
  label(key: string) {
    return (
      this.config().fields.find((f) => f.key === key)?.label ??
      (key === "status" ? "Estado" : key)
    );
  }
  display(row: DataRow, key: string): string {
    const value = row[key];
    if (value === null || value === undefined || value === "") return "—";
    const f = this.config().fields.find((x) => x.key === key);
    if (f?.relation)
      return String(
        this.options()[f.relation]?.find((x) => x.id === value)?.name ?? value,
      );
    if (key === "unitPrice") return euro(Number(value));
    if (key === "occurredAt") return new Date(String(value)).toLocaleString("es-ES", { dateStyle: "short", timeStyle: "short" });
    if (key === "movementType") return ({ OPENING: "Saldo inicial", IN: "Entrada", OUT: "Salida", CLOSED: "Baja" } as Record<string, string>)[String(value)] ?? String(value);
    if (key === "delta") return Number(value) > 0 ? "+" + value : String(value);
    if (key === "active") return value ? "Activo" : "Inactivo";
    if (key === "status")
      return (
        (
          {
            LOW: "Stock bajo",
            EXCESS: "Exceso",
            OK: "Correcto",
            ACTIVE: "Activo",
            INACTIVE: "Inactivo",
          } as Record<string, string>
        )[String(value)] ?? String(value)
      );
    if (key === "name" && this.resource() === "roles")
      return (
        (
          { ADMIN: "ADMIN", MANAGER: "MANAGER", VIEWER: "VIEWER" } as Record<
            string,
            string
          >
        )[String(value)] ?? String(value)
      );
    return String(value);
  }
  search(event: Event) {
    this.query.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }
  open(row?: DataRow, readOnly = false) {
    this.editingId.set(row?.id ?? null);
    this.readOnly.set(readOnly);
    this.formError.set("");
    const controls: Record<string, FormControl> = {};
    for (const f of this.config().fields) {
      const validators = [];
      if (f.required || (f.type === "password" && !row))
        validators.push(Validators.required);
      if (f.max) validators.push(Validators.maxLength(f.max));
      if (f.minimum !== undefined) validators.push(Validators.min(f.minimum));
      if (f.type === "email") validators.push(Validators.email);
      if (f.type === "password") validators.push(Validators.minLength(12));
      const initial =
        f.type === "password"
          ? ""
          : (row?.[f.key] ??
            (f.type === "boolean"
              ? true
              : f.type === "number"
                ? 0
                : f.type === "relation"
                  ? null
                  : f.type === "select"
                    ? (f.choices?.[0][0] ?? "")
                    : ""));
      controls[f.key] = new FormControl(
        { value: initial, disabled: readOnly || (this.resource() === "inventory" && !!row && ["storeId", "productId"].includes(f.key)) },
        validators,
      );
    }
    this.form = new FormGroup(controls);
    this.editor.set(true);
  }
  close() {
    if (!this.saving()) this.editor.set(false);
  }
  async save() {
    if (this.form.invalid || this.saving() || !this.canWrite()) return;
    this.saving.set(true);
    this.formError.set("");
    const resource = this.resource();
    try {
      const data = { ...this.form.getRawValue() };
      if (["stores", "products", "suppliers", "users"].includes(resource))
        data["companyId"] = this.auth.session()?.companyId;
      if (this.editingId() === null) await this.api.create(resource, data);
      else await this.api.save(resource, data, this.editingId()!);
      this.editor.set(false);
      this.success.set("Cambios guardados correctamente.");
      await this.load();
    } catch (e) {
      this.formError.set(errorMessage(e));
    } finally {
      this.saving.set(false);
    }
  }
  async remove(id: number) {
    this.saving.set(true);
    this.formError.set("");
    try {
      await this.api.remove(this.resource(), id);
      this.confirmDelete.set(null);
      this.success.set("Registro eliminado.");
      await this.load();
    } catch (e) {
      this.formError.set(errorMessage(e));
    } finally {
      this.saving.set(false);
    }
  }
  exportData() {
    exportCsv("lumora-" + this.resource().replaceAll("/", "-"), [
      ["ID", ...this.config().columns.map((c) => this.label(c))],
      ...this.filtered().map((row) => [
        row.id,
        ...this.config().columns.map((c) => this.display(row, c)),
      ]),
    ]);
  }
}
