import {
  color,
  coverCloth,
  coverOpacity,
  elevation,
  font,
  maxFontSizeMultiplier,
  motion,
  radius,
  size,
  space,
  type,
  type Mode,
  type Shadow,
  type TextStyle,
} from "./tokens.ts";

export type FontFace = { name: string; family: string; weight: TextStyle["weight"] };

const faceName = (style: TextStyle) => `${font[style.font].family.replaceAll(" ", "")}-${style.weight}`;

export const fontFaces: FontFace[] = [
  ...new Map(
    Object.values(type).map((style): [string, FontFace] => [
      faceName(style),
      { name: faceName(style), family: font[style.font].family, weight: style.weight },
    ]),
  ).values(),
];

type NativeTextStyle = { fontFamily: string; fontSize: number; lineHeight: number };
type BoxShadow = { offsetX: number; offsetY: number; blurRadius: number; color: string };

const nativeType = Object.fromEntries(
  Object.entries(type).map(([name, style]) => [
    name,
    { fontFamily: faceName(style), fontSize: style.size, lineHeight: style.lineHeight },
  ]),
) as Record<keyof typeof type, NativeTextStyle>;

const boxShadow = (shadow: Shadow | null): BoxShadow[] =>
  shadow ? [{ offsetX: 0, offsetY: shadow.offsetY, blurRadius: shadow.blur, color: shadow.color }] : [];

function theme(mode: Mode) {
  return {
    colors: color[mode],
    coverCloth: coverCloth[mode],
    coverOpacity: coverOpacity[mode],
    shadow: { raised: boxShadow(elevation[mode].raised), overlay: boxShadow(elevation[mode].overlay) },
    type: nativeType,
    maxFontSizeMultiplier,
    space,
    radius,
    size,
    motion,
  };
}

export type Theme = ReturnType<typeof theme>;

export const themes: Record<Mode, Theme> = { light: theme("light"), dark: theme("dark") };
