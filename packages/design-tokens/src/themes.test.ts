import { describe, expect, it } from "vitest";
import { fontFaces, themes } from "./themes.ts";
import { color, space } from "./tokens.ts";

function shape(value: unknown): unknown {
  if (Array.isArray(value)) return "array";
  if (value && typeof value === "object") {
    return Object.fromEntries(Object.entries(value).map(([key, inner]) => [key, shape(inner)]));
  }
  return typeof value;
}

describe("themes", () => {
  it("give light and dark the same shape, as Unistyles needs one theme type", () => {
    expect(shape(themes.dark)).toEqual(shape(themes.light));
  });

  it("carry each mode's own colors", () => {
    expect(themes.light.colors).toEqual(color.light);
    expect(themes.dark.colors).toEqual(color.dark);
  });

  it("turn text styles into React Native styles with one loaded face per weight", () => {
    expect(themes.light.type.body).toEqual({ fontFamily: "AtkinsonHyperlegibleNext-400", fontSize: 17, lineHeight: 24 });
    expect(themes.light.type.title1).toEqual({ fontFamily: "Newsreader-500", fontSize: 28, lineHeight: 34 });
  });

  it("list every face the text styles use, so the app loads exactly those", () => {
    const used = new Set(Object.values(themes.light.type).map((style) => style.fontFamily));
    expect(new Set(fontFaces.map((face) => face.name))).toEqual(used);
    expect(fontFaces).toContainEqual({ name: "Newsreader-600", family: "Newsreader", weight: 600 });
  });

  it("show elevation as a shadow in light mode and leave it to the surface color in dark mode", () => {
    expect(themes.light.shadow.overlay).toEqual([{ offsetX: 0, offsetY: 8, blurRadius: 24, color: "#2A1E1233" }]);
    expect(themes.dark.shadow.overlay).toEqual([]);
  });

  it("share spacing, scaling cap and motion between modes", () => {
    expect(themes.dark.space).toBe(space);
    expect(themes.light.maxFontSizeMultiplier).toBe(2);
    expect(themes.dark.coverOpacity).toBe(0.88);
  });
});
