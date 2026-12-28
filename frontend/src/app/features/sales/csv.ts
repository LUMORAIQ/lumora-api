import { SaleInput } from "../../core/api";
export const SALE_CSV_HEADER = [
  "saleDate",
  "saleType",
  "paymentMethod",
  "storeId",
  "productId",
  "quantity",
  "unitPrice",
  "discount",
  "tax",
];
export function splitCsv(text: string, sep: string): string[][] {
  const result: string[][] = [];
  let row: string[] = [],
    value = "",
    quoted = false,
    closed = false;
  const finish = () => {
    row.push(value.trim());
    value = "";
    closed = false;
  };
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (quoted) {
      if (c === '"' && text[i + 1] === '"') {
        value += '"';
        i++;
      } else if (c === '"') {
        quoted = false;
        closed = true;
      } else value += c;
      continue;
    }
    if (c === '"') {
      if (value.trim() || closed) throw new Error("Comillas CSV incorrectas.");
      quoted = true;
      continue;
    }
    if (c === sep) {
      finish();
      continue;
    }
    if (c === "\n" || c === "\r") {
      if (c === "\r" && text[i + 1] === "\n") i++;
      finish();
      if (row.some(Boolean)) result.push(row);
      row = [];
      continue;
    }
    if (closed && !/\s/.test(c))
      throw new Error("Contenido después de una celda entrecomillada.");
    value += c;
  }
  if (quoted) throw new Error("Hay una celda entrecomillada sin cerrar.");
  finish();
  if (row.some(Boolean)) result.push(row);
  return result;
}
export function parseSalesCsv(text: string): SaleInput[] {
  const source = text.replace(/^\uFEFF/, "");
  const headerLine = source.split(/\r?\n/)[0];
  const sep = headerLine.includes(";") ? ";" : ",";
  const [header, ...rows] = splitCsv(source, sep);
  if (
    !header ||
    SALE_CSV_HEADER.some((h, i) => h !== header[i]) ||
    header.length !== SALE_CSV_HEADER.length
  )
    throw new Error("Las columnas deben ser: " + SALE_CSV_HEADER.join(sep));
  if (!rows.length || rows.length > 500)
    throw new Error("Importa entre 1 y 500 filas.");
  return rows.map((row, i) => {
    const line = i + 2,
      fail = (message: string): never => {
        throw new Error("Fila " + line + ": " + message);
      };
    if (row.length !== 9 || row.some((v) => !v))
      fail("faltan campos o hay columnas adicionales.");
    const [
      saleDate,
      saleType,
      paymentMethod,
      store,
      product,
      qty,
      price,
      discount,
      tax,
    ] = row;
    if (
      !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(saleDate) ||
      Number.isNaN(Date.parse(saleDate)) ||
      new Date(saleDate) > new Date()
    )
      fail("fecha inválida o futura (AAAA-MM-DDTHH:mm).");
    if (saleType !== "POS" && saleType !== "ECOMMERCE")
      fail("canal debe ser POS o ECOMMERCE.");
    const numeric = (value: string) => {
      const normalized = sep === ";" ? value.replace(",", ".") : value;
      if (!/^\d+(\.\d{1,2})?$/.test(normalized))
        fail("cantidad o importe inválido.");
      const n = Number(normalized);
      if (!Number.isFinite(n)) fail("importe inválido.");
      return n;
    };
    const storeId = numeric(store),
      productId = numeric(product),
      quantity = numeric(qty),
      unitPrice = numeric(price),
      disc = numeric(discount),
      vat = numeric(tax);
    if (
      [storeId, productId, quantity].some(
        (n) => !Number.isSafeInteger(n) || n <= 0,
      ) ||
      quantity > 100000
    )
      fail("IDs y cantidad deben ser enteros positivos.");
    if (disc > quantity * unitPrice)
      fail("el descuento supera el importe bruto.");
    return {
      saleDate,
      saleType: saleType as SaleInput["saleType"],
      paymentMethod,
      storeId,
      items: [{ productId, quantity, unitPrice, discount: disc, tax: vat }],
    };
  });
}
