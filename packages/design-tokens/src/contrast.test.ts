import { describe, expect, it } from "vitest";
import { contrastRatio } from "./contrast.ts";

describe("contrastRatio", () => {
  it("is 21 for black on white, either way round", () => {
    expect(contrastRatio("#000000", "#FFFFFF")).toBeCloseTo(21, 5);
    expect(contrastRatio("#ffffff", "#000000")).toBeCloseTo(21, 5);
  });

  it("is 1 for a color on itself", () => {
    expect(contrastRatio("#7A5C3E", "#7a5c3e")).toBe(1);
  });

  it("matches the WCAG reference value for mid grey on white", () => {
    expect(contrastRatio("#767676", "#FFFFFF")).toBeCloseTo(4.54, 2);
  });

  it("rejects a value that is not a six-digit hex color", () => {
    expect(() => contrastRatio("red", "#FFFFFF")).toThrow(/red/);
  });
});
