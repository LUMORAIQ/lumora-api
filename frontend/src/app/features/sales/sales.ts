import { Component, inject, signal, computed, OnInit } from "@angular/core";
import { FormsModule } from "@angular/forms";
import {
  Api,
  Auth,
  Sale,
  SaleInput,
  SaleLine,
  Store,
  Product,
  euro,
  errorMessage,
  exportCsv,
  localDate,
} from "../../core/api";
import { parseSalesCsv, SALE_CSV_HEADER } from "./csv";
@Component({
  selector: "app-sales",
  imports: [FormsModule],
  template: `
    <header class="page-header">
      <div>
        <p class="eyebrow dark">OPERACIONES</p>
        <h1>Ventas</h1>
        <p class="muted">
          Registra y consulta transacciones comerciales por tienda.
        </p>
      </div>
      <div class="header-actions">
        <button
          class="secondary"
          (click)="exportData()"
          [disabled]="!filtered().length"
        >
          ↓ Exportar
        </button>
        @if (auth.canWrite()) {
          <button
            class="secondary"
            (click)="openImport()"
            [disabled]="loading() || !stores().length || !products().length"
          >
            ↑ Importar CSV</button
          ><button
            class="primary"
            (click)="open()"
            [disabled]="loading() || !stores().length || !products().length"
          >
            ＋ Nueva venta
          </button>
        }
      </div>
    </header>
    @if (
      !loading() &&
      !error() &&
      auth.canWrite() &&
      (!stores().length || !products().length)
    ) {
      <p class="muted">
        Antes de registrar ventas, crea al menos una tienda y un producto en sus
        módulos correspondientes.
      </p>
    }
    @if (error()) {
      <p role="alert" class="error">
        {{ error() }}
        <button class="link-button" (click)="load()">Reintentar</button>
      </p>
    }
    @if (success()) {
      <p role="status" class="success">{{ success() }}</p>
    }
    <div class="mini-kpis">
      <div class="card">
        <small>Transacciones registradas</small
        ><strong>{{ rows().length }}</strong>
      </div>
      <div class="card">
        <small>Facturación de la selección</small
        ><strong>{{ money(total()) }}</strong>
      </div>
      <div class="card">
        <small>Tiendas con ventas en selección</small
        ><strong>{{ storeCount() }}</strong>
      </div>
    </div>
    <section class="card record-card">
      <div class="record-toolbar">
        <div>
          <h2>
            Historial de ventas
            <span class="count">{{ filtered().length }}</span>
          </h2>
          <p>Importes netos, impuestos y totales</p>
        </div>
        <div class="search-wrap">
          <span>⌕</span
          ><input
            aria-label="Buscar venta"
            placeholder="Buscar ID, tienda o canal…"
            [ngModel]="query()"
            (ngModelChange)="query.set($event); page.set(1)"
          />
        </div>
        <select
          aria-label="Filtrar por tienda"
          [ngModel]="filterStore()"
          (ngModelChange)="filterStore.set($event); page.set(1)"
        >
          <option value="">Todas las tiendas</option>
          @for (s of stores(); track s.id) {
            <option [value]="s.id">{{ s.name }}</option>
          }
        </select>
      </div>
      @if (loading()) {
        <div class="loading-panel">
          <span class="spinner"></span> Cargando ventas…
        </div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Referencia</th>
                <th>Fecha</th>
                <th>Tienda</th>
                <th>Canal</th>
                <th>Pago</th>
                <th>Total</th>
                <th class="align-right">Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (s of visible(); track s.id) {
                <tr>
                  <td>
                    <strong>#{{ s.id }}</strong>
                  </td>
                  <td>{{ s.saleDate.slice(0, 16).replace("T", " ") }}</td>
                  <td>{{ storeName(s.storeId) }}</td>
                  <td>
                    <span class="status neutral">{{
                      s.saleType === "POS" ? "Tienda física" : "Online"
                    }}</span>
                  </td>
                  <td>{{ s.paymentMethod }}</td>
                  <td>
                    <strong>{{ money(s.total) }}</strong>
                  </td>
                  <td class="align-right">
                    <div class="row-actions">
                      <button class="secondary compact" (click)="open(s)">
                        {{ auth.canWrite() ? "Editar" : "Ver" }}
                      </button>
                      @if (auth.canWrite()) {
                        <button
                          class="icon-button danger"
                          aria-label="Eliminar venta"
                          (click)="deleting.set(s); formError.set('')"
                        >
                          ×
                        </button>
                      }
                    </div>
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="7" class="empty">
                    No hay ventas para esta selección.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="pagination">
          <span
            >{{ filtered().length ? (page() - 1) * 12 + 1 : 0 }} –
            {{ Math.min(page() * 12, filtered().length) }} de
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
    @if (edit(); as sale) {
      <div class="modal-backdrop" (click)="close()">
        <section
          class="modal sale-modal"
          role="dialog"
          aria-modal="true"
          aria-labelledby="sale-title"
          (click)="$event.stopPropagation()"
        >
          <div class="modal-head">
            <div>
              <h2 id="sale-title">
                {{ editId() ? "Venta #" + editId() : "Nueva venta" }}
              </h2>
              <p>Totales calculados y guardados en una sola transacción.</p>
            </div>
            <button class="icon-button" aria-label="Cerrar" (click)="close()">
              ×
            </button>
          </div>
          <form #saleForm="ngForm" (ngSubmit)="save()">
            <div class="form-grid">
              <label
                >Fecha y hora<input
                  type="datetime-local"
                  name="saleDate"
                  [(ngModel)]="sale.saleDate"
                  required
                  [disabled]="!auth.canWrite()" /></label
              ><label
                >Tienda<select
                  name="store"
                  [(ngModel)]="sale.storeId"
                  required
                  [disabled]="!auth.canWrite()"
                >
                  <option [ngValue]="0">Seleccionar</option>
                  @for (s of stores(); track s.id) {
                    <option [ngValue]="s.id">{{ s.name }}</option>
                  }
                </select></label
              ><label
                >Canal<select
                  name="channel"
                  [(ngModel)]="sale.saleType"
                  [disabled]="!auth.canWrite()"
                >
                  <option value="POS">Tienda física</option>
                  <option value="ECOMMERCE">Online</option>
                </select></label
              ><label
                >Método de pago<input
                  name="payment"
                  [(ngModel)]="sale.paymentMethod"
                  maxlength="50"
                  required
                  [disabled]="!auth.canWrite()"
              /></label>
            </div>
            <h3>Líneas de venta</h3>
            <div class="line-header">
              <span>Producto</span><span>Ud.</span><span>Precio €</span
              ><span>Desc. €</span><span>IVA €</span><span></span>
            </div>
            @for (line of sale.items; track $index; let i = $index) {
              <div class="sale-line">
                <select
                  [attr.aria-label]="'Producto ' + (i + 1)"
                  [name]="'product' + i"
                  [(ngModel)]="line.productId"
                  (ngModelChange)="setProduct(line)"
                  required
                  [disabled]="!auth.canWrite()"
                >
                  <option [ngValue]="0">Producto</option>
                  @for (p of products(); track p.id) {
                    <option [ngValue]="p.id">{{ p.name }}</option>
                  }</select
                ><input
                  [attr.aria-label]="'Cantidad ' + (i + 1)"
                  [name]="'qty' + i"
                  type="number"
                  min="1"
                  step="1"
                  [(ngModel)]="line.quantity"
                  required
                  [disabled]="!auth.canWrite()"
                /><input
                  [attr.aria-label]="'Precio ' + (i + 1)"
                  [name]="'price' + i"
                  type="number"
                  min="0"
                  step="0.01"
                  [(ngModel)]="line.unitPrice"
                  required
                  [disabled]="!auth.canWrite()"
                /><input
                  [attr.aria-label]="'Descuento ' + (i + 1)"
                  [name]="'discount' + i"
                  type="number"
                  min="0"
                  step="0.01"
                  [(ngModel)]="line.discount"
                  required
                  [disabled]="!auth.canWrite()"
                /><input
                  [attr.aria-label]="'Impuesto ' + (i + 1)"
                  [name]="'tax' + i"
                  type="number"
                  min="0"
                  step="0.01"
                  [(ngModel)]="line.tax"
                  required
                  [disabled]="!auth.canWrite()"
                />
                @if (auth.canWrite()) {
                  <button
                    type="button"
                    class="icon-button danger"
                    aria-label="Quitar línea"
                    [disabled]="sale.items.length <= 1"
                    (click)="sale.items.splice(i, 1)"
                  >
                    ×
                  </button>
                }
              </div>
            }
            @if (auth.canWrite()) {
              <button
                class="secondary"
                type="button"
                (click)="sale.items.push(newLine())"
              >
                ＋ Añadir producto
              </button>
            }
            <div class="sale-totals">
              <span
                >Subtotal <strong>{{ money(subtotal(sale)) }}</strong></span
              ><span
                >Impuestos <strong>{{ money(taxes(sale)) }}</strong></span
              ><span
                >Total
                <strong>{{ money(subtotal(sale) + taxes(sale)) }}</strong></span
              >
            </div>
            @if (formError()) {
              <p class="error" role="alert">{{ formError() }}</p>
            }
            <div class="modal-actions">
              <button type="button" class="secondary" (click)="close()">
                Cerrar
              </button>
              @if (auth.canWrite()) {
                <button
                  type="submit"
                  class="primary"
                  [disabled]="saving() || saleForm.invalid"
                >
                  {{ saving() ? "Guardando…" : "Guardar venta" }}
                </button>
              }
            </div>
          </form>
        </section>
      </div>
    }
    @if (importing()) {
      <div class="modal-backdrop" (click)="cancelImport()">
        <section
          class="modal"
          role="dialog"
          aria-modal="true"
          (click)="$event.stopPropagation()"
        >
          <div class="modal-head">
            <div>
              <h2>Importar ventas desde CSV</h2>
              <p>Cada fila crea una venta de un producto. Máximo 500 filas.</p>
            </div>
            <button
              class="icon-button"
              aria-label="Cerrar"
              (click)="cancelImport()"
            >
              ×
            </button>
          </div>
          <button class="secondary" (click)="template()">
            ↓ Descargar plantilla CSV
          </button>
          <p class="muted">
            Usa IDs de tiendas y productos existentes; puedes exportarlos desde
            sus módulos. Importes en EUR y fecha local ISO. No modifica el stock
            actual.
          </p>
          <label
            >Selecciona un archivo CSV<input
              type="file"
              accept=".csv,text/csv"
              (change)="readFile($event)"
          /></label>
          @if (preview().length) {
            <div class="success">
              {{ preview().length }} filas listas para importar. Total:
              {{ money(importTotal()) }}
            </div>
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Tienda</th>
                    <th>Producto</th>
                    <th>Cantidad</th>
                  </tr>
                </thead>
                <tbody>
                  @for (s of preview().slice(0, 5); track $index) {
                    <tr>
                      <td>{{ s.saleDate.slice(0, 10) }}</td>
                      <td>{{ storeName(s.storeId) }}</td>
                      <td>{{ productName(s.items[0].productId) }}</td>
                      <td>{{ s.items[0].quantity }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
            <p class="muted">
              Vista previa de las cinco primeras filas. Volver a importar un
              archivo creará nuevas ventas.
            </p>
          }
          @if (formError()) {
            <p class="error" role="alert">{{ formError() }}</p>
          }
          <div class="modal-actions">
            <button class="secondary" (click)="cancelImport()">Cancelar</button
            ><button
              class="primary"
              [disabled]="saving() || !preview().length"
              (click)="importSales()"
            >
              {{ saving() ? "Importando…" : "Confirmar importación" }}
            </button>
          </div>
        </section>
      </div>
    }
    @if (deleting(); as s) {
      <div class="modal-backdrop">
        <section class="modal small-modal" role="alertdialog" aria-modal="true">
          <h2>¿Eliminar venta #{{ s.id }}?</h2>
          <p>
            Se eliminarán también sus líneas. Los indicadores se recalcularán al
            actualizar.
          </p>
          @if (formError()) {
            <p class="error">{{ formError() }}</p>
          }
          <div class="modal-actions">
            <button class="secondary" (click)="deleting.set(null)">
              Cancelar</button
            ><button
              class="destructive"
              [disabled]="saving()"
              (click)="remove(s.id)"
            >
              Eliminar
            </button>
          </div>
        </section>
      </div>
    }
  `,
})
export class Sales implements OnInit {
  api = inject(Api);
  auth = inject(Auth);
  rows = signal<Sale[]>([]);
  stores = signal<Store[]>([]);
  products = signal<Product[]>([]);
  error = signal("");
  success = signal("");
  formError = signal("");
  loading = signal(false);
  saving = signal(false);
  query = signal("");
  filterStore = signal("");
  page = signal(1);
  edit = signal<SaleInput | null>(null);
  editId = signal<number | null>(null);
  deleting = signal<Sale | null>(null);
  importing = signal(false);
  preview = signal<SaleInput[]>([]);
  money = euro;
  Math = Math;
  filtered = computed(() =>
    this.rows().filter(
      (s) =>
        (!this.filterStore() || String(s.storeId) === this.filterStore()) &&
        [
          s.id,
          this.storeName(s.storeId),
          s.saleType,
          s.paymentMethod,
          s.saleDate,
        ]
          .join(" ")
          .toLowerCase()
          .includes(this.query().toLowerCase()),
    ),
  );
  pages = computed(() => Math.max(1, Math.ceil(this.filtered().length / 12)));
  visible = computed(() =>
    this.filtered().slice((this.page() - 1) * 12, this.page() * 12),
  );
  total = computed(() => this.filtered().reduce((sum, s) => sum + s.total, 0));
  storeCount = computed(
    () => new Set(this.filtered().map((s) => s.storeId)).size,
  );
  importTotal = computed(() =>
    this.preview().reduce(
      (sum, s) => sum + this.subtotal(s) + this.taxes(s),
      0,
    ),
  );
  async ngOnInit() {
    await this.load();
  }
  async load() {
    this.loading.set(true);
    this.error.set("");
    try {
      const [rows, stores, products] = await Promise.all([
        this.api.list<Sale>("sales"),
        this.api.list<Store>("stores"),
        this.api.list<Product>("products"),
      ]);
      this.rows.set(rows.sort((a, b) => b.saleDate.localeCompare(a.saleDate)));
      this.stores.set(stores);
      this.products.set(products);
      this.page.set(1);
    } catch (e) {
      this.error.set(errorMessage(e));
    } finally {
      this.loading.set(false);
    }
  }
  storeName(id: number) {
    return this.stores().find((s) => s.id === id)?.name ?? "#" + id;
  }
  productName(id: number) {
    return this.products().find((p) => p.id === id)?.name ?? "#" + id;
  }
  newLine(): SaleLine {
    return { productId: 0, quantity: 1, unitPrice: 0, discount: 0, tax: 0 };
  }
  setProduct(line: SaleLine) {
    line.unitPrice =
      this.products().find((p) => p.id === line.productId)?.unitPrice ?? 0;
  }
  open(s?: Sale) {
    this.formError.set("");
    this.editId.set(s?.id ?? null);
    const now = new Date(),
      date = localDate(now) + "T" + now.toTimeString().slice(0, 5);
    this.edit.set(
      s
        ? {
            saleDate: s.saleDate.slice(0, 16),
            saleType: s.saleType,
            paymentMethod: s.paymentMethod,
            storeId: s.storeId,
            items: s.items.map((i) => ({ ...i })),
          }
        : {
            saleDate: date,
            saleType: "POS",
            paymentMethod: "CARD",
            storeId: this.stores()[0]?.id ?? 0,
            items: [this.newLine()],
          },
    );
  }
  close() {
    if (!this.saving()) this.edit.set(null);
  }
  subtotal(s: SaleInput) {
    return s.items.reduce(
      (total, i) =>
        total + (i.quantity || 0) * (i.unitPrice || 0) - (i.discount || 0),
      0,
    );
  }
  taxes(s: SaleInput) {
    return s.items.reduce((total, i) => total + (i.tax || 0), 0);
  }
  async save() {
    const s = this.edit();
    if (!s || this.saving() || !this.auth.canWrite()) return;
    this.formError.set("");
    if (
      !s.storeId ||
      !s.items.length ||
      s.items.some(
        (l) =>
          !l.productId ||
          !Number.isInteger(l.quantity) ||
          l.quantity <= 0 ||
          l.discount > l.quantity * l.unitPrice,
      )
    ) {
      this.formError.set(
        "Revisa la tienda, los productos, las cantidades y los descuentos.",
      );
      return;
    }
    this.saving.set(true);
    try {
      const data = {
        ...s,
        items: s.items.map(
          ({ productId, quantity, unitPrice, discount, tax }) => ({
            productId,
            quantity,
            unitPrice,
            discount,
            tax,
          }),
        ),
      };
      if (this.editId()) await this.api.save("sales", data, this.editId()!);
      else await this.api.create("sales", data);
      this.edit.set(null);
      this.success.set("Venta guardada correctamente.");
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
      await this.api.remove("sales", id);
      this.deleting.set(null);
      this.success.set("Venta eliminada.");
      await this.load();
    } catch (e) {
      this.formError.set(errorMessage(e));
    } finally {
      this.saving.set(false);
    }
  }
  exportData() {
    exportCsv("lumora-ventas", [
      [
        "ID",
        "Fecha",
        "Tienda",
        "Canal",
        "Forma de pago",
        "Subtotal",
        "Impuestos",
        "Total",
      ],
      ...this.filtered().map((s) => [
        s.id,
        s.saleDate,
        this.storeName(s.storeId),
        s.saleType,
        s.paymentMethod,
        s.subtotal,
        s.tax,
        s.total,
      ]),
    ]);
  }
  openImport() {
    this.preview.set([]);
    this.formError.set("");
    this.importing.set(true);
  }
  cancelImport() {
    if (!this.saving()) this.importing.set(false);
  }
  template() {
    const s = this.stores()[0],
      p = this.products()[0];
    exportCsv("lumora-plantilla-ventas", [
      SALE_CSV_HEADER,
      [
        localDate() + "T00:00",
        "POS",
        "CARD",
        s?.id ?? 1,
        p?.id ?? 1,
        1,
        p?.unitPrice ?? 10,
        0,
        1,
      ],
    ]);
  }
  async readFile(event: Event) {
    this.preview.set([]);
    this.formError.set("");
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    try {
      if (file.size > 1024 * 1024)
        throw new Error("El archivo no puede superar 1 MB.");
      const rows = parseSalesCsv(await file.text());
      for (const [i, s] of rows.entries()) {
        if (
          !this.stores().some((x) => x.id === s.storeId) ||
          !this.products().some((x) => x.id === s.items[0].productId)
        )
          throw new Error(
            "Fila " +
              (i + 2) +
              ": tienda o producto no pertenece a esta empresa.",
          );
      }
      this.preview.set(rows);
    } catch (e) {
      this.formError.set(errorMessage(e));
    }
  }
  async importSales() {
    if (!this.preview().length || this.saving()) return;
    this.saving.set(true);
    this.formError.set("");
    try {
      const count = this.preview().length;
      await this.api.create("sales/import", { sales: this.preview() });
      this.importing.set(false);
      this.success.set(count + " ventas importadas correctamente.");
      await this.load();
    } catch (e) {
      this.formError.set(errorMessage(e));
    } finally {
      this.saving.set(false);
    }
  }
}
