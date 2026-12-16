import { describe, expect, it } from "vitest";
import { contrastRatio } from "./contrast.ts";
import { color, coverCloth, motion, radius, space, type } from "./tokens.ts";

const TEXT = 4.5;
const NON_TEXT = 3;

describe.each(["light", "dark"] as const)("%s colors", (mode) => {
  const scheme = color[mode];
  const backgrounds = Object.entries(scheme.background);

  it.each(Object.entries(scheme.text))("text %s reaches 4.5:1 on every background", (_, text) => {
    for (const [name, background] of backgrounds) {
      expect(contrastRatio(text, background), `on ${name}`).toBeGreaterThanOrEqual(TEXT);
    }
  });

  it.each(Object.entries(scheme.fill))("text on the %s fill reaches 4.5:1", (role, fill) => {
    expect(contrastRatio(scheme.onFill[role as keyof typeof scheme.onFill], fill)).toBeGreaterThanOrEqual(TEXT);
  });

  it("the title on a cover placeholder reaches 4.5:1", () => {
    expect(contrastRatio(scheme.cover.title, scheme.cover.placeholder)).toBeGreaterThanOrEqual(TEXT);
  });

  it.each(coverCloth[mode])("the title on the cover cloth %s reaches 4.5:1", (cloth) => {
    expect(contrastRatio(scheme.cover.title, cloth)).toBeGreaterThanOrEqual(TEXT);
  });

  it.each([...Object.entries(scheme.fill), ["control line", scheme.line.control], ["focus line", scheme.line.focus]])(
    "%s reaches 3:1 against every background",
    (_, foreground) => {
      for (const [name, background] of backgrounds) {
        expect(contrastRatio(foreground, background), `on ${name}`).toBeGreaterThanOrEqual(NON_TEXT);
      }
    },
  );
});

describe("dark colors", () => {
  it("never reuse a light value", () => {
    const lightValues = new Set(Object.values(color.light).flatMap((group) => Object.values(group)));
    const reused = Object.values(color.dark)
      .flatMap((group) => Object.entries(group))
      .filter(([, value]) => lightValues.has(value));
    expect(reused).toEqual([]);
  });
});

describe("cover cloths", () => {
  it("offer the same number of colors in both modes and never reuse a light value in dark", () => {
    expect(coverCloth.dark).toHaveLength(coverCloth.light.length);
    expect(coverCloth.dark.filter((value) => coverCloth.light.includes(value))).toEqual([]);
  });
});

describe("scales", () => {
  it("keep spacing on the 4 pt grid", () => {
    for (const value of Object.values(space)) {
      expect(value % 4).toBe(0);
    }
  });

  it("keep every text style at 11 pt or more, body at 17 pt", () => {
    for (const style of Object.values(type)) {
      expect(style.size).toBeGreaterThanOrEqual(11);
    }
    expect(type.body.size).toBeGreaterThanOrEqual(17);
  });

  it("keep line height between 120% and 145% of the size", () => {
    for (const [name, style] of Object.entries(type)) {
      const ratio = style.lineHeight / style.size;
      expect(ratio, name).toBeGreaterThanOrEqual(1.2);
      expect(ratio, name).toBeLessThanOrEqual(1.45);
    }
  });

  it("keep durations within 400 ms and exits shorter than entrances", () => {
    for (const value of Object.values(motion.duration)) {
      expect(value).toBeLessThanOrEqual(400);
    }
    expect(motion.duration.exit).toBeLessThan(motion.duration.enter);
  });

  it("give each component role its own radius", () => {
    const values = Object.values(radius);
    expect(new Set(values).size).toBe(values.length);
  });
});
