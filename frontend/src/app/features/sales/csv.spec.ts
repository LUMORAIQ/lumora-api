import { describe, it, expect } from "vitest";
import { parseSalesCsv, SALE_CSV_HEADER, splitCsv } from "./csv";
describe("CSV import", () => {
  const head = SALE_CSV_HEADER.join(";");
  it("parses semicolon separated values with decimal comma and quoted field", () => {
    const [sale] = parseSalesCsv(
      head + '\n2026-01-01T10:00;POS;"CARD; VISA";1;2;3;2,50;0,50;1,20',
    );
    expect(sale.paymentMethod).toBe("CARD; VISA");
    expect(sale.items[0].unitPrice).toBe(2.5);
  });
  it("supports quoted comma-separated fields and escaped quotes", () => {
    expect(splitCsv('a,b\n"hello, ""world""",x', ",")).toEqual([
      ["a", "b"],
      ['hello, "world"', "x"],
    ]);
  });
  it("rejects invalid header, foreign numeric format and excess discount", () => {
    expect(() => parseSalesCsv("a;b\n1;2")).toThrow("columnas");
    expect(() =>
      parseSalesCsv(head + "\n2026-01-01T10:00;POS;CARD;1;2;0;2;0;0"),
    ).toThrow("enteros");
    expect(() =>
      parseSalesCsv(head + "\n2026-01-01T10:00;POS;CARD;1;2;1;2;3;0"),
    ).toThrow("descuento");
  });
});
