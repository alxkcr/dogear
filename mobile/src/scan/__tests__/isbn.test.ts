import { isbnFromBarcode } from "../isbn";

describe("isbnFromBarcode", () => {
  it.each(["9780441172719", "9791032305690"])("reads %s as an ISBN-13", (barcode) => {
    expect(isbnFromBarcode(barcode)).toBe(barcode);
  });

  it("rejects an ISBN whose check digit doesn't match", () => {
    expect(isbnFromBarcode("9780441172718")).toBeNull();
  });

  it("rejects an EAN-13 that isn't a book", () => {
    expect(isbnFromBarcode("4006381333931")).toBeNull();
  });

  it.each(["978044117271", "97804411727190", "978044117271X", ""])("rejects %p", (barcode) => {
    expect(isbnFromBarcode(barcode)).toBeNull();
  });
});
