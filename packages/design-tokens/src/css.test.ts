import { describe, expect, it } from "vitest";
import { toCss } from "./css.ts";
import { color } from "./tokens.ts";

function block(css: string, selector: string): Record<string, string> {
  const start = css.indexOf(`${selector} {`);
  expect(start, `no block for ${selector}`).toBeGreaterThanOrEqual(0);
  const open = css.indexOf("{", start + selector.length);
  const body = css.slice(open + 1, css.indexOf("}", open));
  return Object.fromEntries(
    body
      .split(";")
      .map((declaration) => declaration.trim())
      .filter(Boolean)
      .map((declaration) => {
        const colon = declaration.indexOf(":");
        return [declaration.slice(0, colon).trim(), declaration.slice(colon + 1).trim()];
      }),
  );
}

describe("toCss", () => {
  const css = toCss();
  const light = block(css, ":root");
  const darkBySystem = block(css, "@media (prefers-color-scheme: dark) {\n  :root");
  const darkByAttribute = block(css, '[data-theme="dark"]');

  it("sets every light color on the root and every dark color for a dark system setting", () => {
    const flat = (mode: "light" | "dark") =>
      Object.entries(color[mode]).flatMap(([group, roles]) =>
        Object.entries(roles).map(([role, value]) => [`--color-${group}-${role}`, value] as const),
      );
    for (const [name, value] of flat("light")) {
      expect(light[name]).toBe(value);
    }
    for (const [name, value] of flat("dark")) {
      expect(darkBySystem[name]).toBe(value);
    }
  });

  it("lets a page force dark mode with data-theme for previews and screenshots", () => {
    expect(darkByAttribute).toEqual(darkBySystem);
    expect(block(css, '[data-theme="light"]')["--color-background-canvas"]).toBe(color.light.background.canvas);
  });

  it("declares both color schemes so form controls follow the mode", () => {
    expect(light["color-scheme"]).toBe("light dark");
  });

  it("sizes text in rem so the browser text size still applies", () => {
    expect(light["--type-body-size"]).toBe("1.0625rem");
    expect(light["--type-body-line-height"]).toBe("1.5rem");
    expect(light["--type-display-font"]).toBe("var(--font-serif)");
    expect(light["--type-body-weight"]).toBe("400");
  });

  it("names both families with fallbacks", () => {
    expect(light["--font-serif"]).toBe('"Newsreader", Georgia, "Times New Roman", serif');
    expect(light["--font-sans"]).toBe('"Atkinson Hyperlegible Next", system-ui, sans-serif');
  });

  it("writes spacing, radii, durations and easing curves with units", () => {
    expect(light["--space-md"]).toBe("16px");
    expect(light["--radius-sheet"]).toBe("24px");
    expect(light["--size-cover-detail"]).toBe("160px");
    expect(light["--size-page"]).toBe("1200px");
    expect(light["--size-icon-regular"]).toBe("24px");
    expect(light["--icon-stroke"]).toBe("1.75");
    expect(light["--duration-feedback"]).toBe("100ms");
    expect(light["--easing-standard"]).toBe("cubic-bezier(0.2, 0, 0, 1)");
  });

  it("uses shadows for elevation in light mode and none in dark mode", () => {
    expect(light["--shadow-overlay"]).toBe("0 8px 24px #2A1E1233");
    expect(darkBySystem["--shadow-overlay"]).toBe("none");
  });

  it("dims covers only in dark mode", () => {
    expect(light["--cover-opacity"]).toBe("1");
    expect(darkBySystem["--cover-opacity"]).toBe("0.88");
  });
});
