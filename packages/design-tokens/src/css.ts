import {
  color,
  coverOpacity,
  elevation,
  font,
  motion,
  radius,
  size,
  space,
  type,
  type Mode,
  type Shadow,
} from "./tokens.ts";

const ROOT_FONT_SIZE = 16;

const rem = (px: number) => `${px / ROOT_FONT_SIZE}rem`;
const shadow = (value: Shadow | null) => (value ? `0 ${value.offsetY}px ${value.blur}px ${value.color}` : "none");

function modeProperties(mode: Mode): [string, string][] {
  return [
    ...Object.entries(color[mode]).flatMap(([group, roles]) =>
      Object.entries(roles).map(([role, value]): [string, string] => [`--color-${group}-${role}`, value]),
    ),
    ["--shadow-raised", shadow(elevation[mode].raised)],
    ["--shadow-overlay", shadow(elevation[mode].overlay)],
    ["--cover-opacity", String(coverOpacity[mode])],
  ];
}

function sharedProperties(): [string, string][] {
  return [
    ["color-scheme", "light dark"],
    ...Object.entries(font).map(([name, { family, fallback }]): [string, string] => [
      `--font-${name}`,
      `"${family}", ${fallback}`,
    ]),
    ...Object.entries(type).flatMap(([name, style]): [string, string][] => [
      [`--type-${name}-font`, `var(--font-${style.font})`],
      [`--type-${name}-size`, rem(style.size)],
      [`--type-${name}-line-height`, rem(style.lineHeight)],
      [`--type-${name}-weight`, String(style.weight)],
    ]),
    ...Object.entries(space).map(([name, value]): [string, string] => [`--space-${name}`, `${value}px`]),
    ...Object.entries(radius).map(([name, value]): [string, string] => [`--radius-${name}`, `${value}px`]),
    ["--size-target", `${size.target.web}px`],
    ["--size-target-primary", `${size.target.webPrimary}px`],
    ["--size-control", `${size.control}px`],
    ["--size-progress", `${size.progress}px`],
    ...Object.entries(size.cover).map(([name, { width }]): [string, string] => [`--size-cover-${name}`, `${width}px`]),
    ["--measure-min", `${size.readingMeasure.min}ch`],
    ["--measure-max", `${size.readingMeasure.max}ch`],
    ["--size-page", `${size.page}px`],
    ...Object.entries(size.icon).map(([name, value]): [string, string] => [`--size-icon-${name}`, `${value}px`]),
    ["--icon-stroke", String(size.iconStroke)],
    ...Object.entries(motion.duration).map(([name, value]): [string, string] => [`--duration-${name}`, `${value}ms`]),
    ...Object.entries(motion.easing).map(([name, curve]): [string, string] => [
      `--easing-${name.replace(/[A-Z]/g, (letter) => `-${letter.toLowerCase()}`)}`,
      `cubic-bezier(${curve.join(", ")})`,
    ]),
  ];
}

const rule = (selector: string, properties: [string, string][], indent = "") =>
  [
    `${indent}${selector} {`,
    ...properties.map(([name, value]) => `${indent}  ${name}: ${value};`),
    `${indent}}`,
  ].join("\n");

export function toCss(): string {
  return [
    "/* Generated from src/tokens.ts by `npm run generate`. Do not edit. */",
    rule(":root", [...sharedProperties(), ...modeProperties("light")]),
    `@media (prefers-color-scheme: dark) {\n${rule(":root", modeProperties("dark"), "  ")}\n}`,
    rule('[data-theme="light"]', modeProperties("light")),
    rule('[data-theme="dark"]', modeProperties("dark")),
    "",
  ].join("\n\n");
}
