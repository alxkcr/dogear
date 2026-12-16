export type Mode = "light" | "dark";

export type ColorScheme = {
  background: { canvas: string; surface: string; raised: string; sunken: string; selected: string; error: string };
  text: { primary: string; secondary: string; accent: string; error: string };
  fill: { accent: string; error: string; inverse: string };
  onFill: { accent: string; error: string; inverse: string };
  line: { control: string; focus: string; divider: string };
  cover: { placeholder: string; title: string };
  overlay: { scrim: string };
};

export const color: Record<Mode, ColorScheme> = {
  light: {
    background: {
      canvas: "#F6F1E7",
      surface: "#FBF8F1",
      raised: "#FFFCF6",
      sunken: "#ECE5D7",
      selected: "#E0EAE2",
      error: "#F7E3DE",
    },
    text: { primary: "#221D18", secondary: "#5A5146", accent: "#2B5A4A", error: "#9B2F24" },
    fill: { accent: "#2B5A4A", error: "#9B2F24", inverse: "#221D18" },
    onFill: { accent: "#FBF8F1", error: "#FBF8F1", inverse: "#F6F1E7" },
    line: { control: "#877C6D", focus: "#2B5A4A", divider: "#DED5C5" },
    cover: { placeholder: "#5A4334", title: "#F3E9D6" },
    overlay: { scrim: "#22180F66" },
  },
  dark: {
    background: {
      canvas: "#16130F",
      surface: "#1F1B17",
      raised: "#29241F",
      sunken: "#100E0B",
      selected: "#1F3830",
      error: "#3B201C",
    },
    text: { primary: "#EEE6D8", secondary: "#B5AB9C", accent: "#8FC2AE", error: "#F29A8E" },
    fill: { accent: "#8FC2AE", error: "#F29A8E", inverse: "#EEE6D8" },
    onFill: { accent: "#10211A", error: "#2A0F0B", inverse: "#16130F" },
    line: { control: "#857B6D", focus: "#9ACBB8", divider: "#3A342D" },
    cover: { placeholder: "#4A3A2E", title: "#E9DDC7" },
    overlay: { scrim: "#000000A3" },
  },
};

export const coverOpacity: Record<Mode, number> = { light: 1, dark: 0.88 };

export const coverCloth: Record<Mode, readonly string[]> = {
  light: ["#6B2E2A", "#2F4A3C", "#2B3F57", "#5A4334", "#4D3550", "#6A5220", "#2E4E52"],
  dark: ["#5A2A27", "#29402F", "#263649", "#4A3A2E", "#43304A", "#5A471F", "#29444A"],
};

export const font = {
  serif: { family: "Newsreader", fallback: 'Georgia, "Times New Roman", serif' },
  sans: { family: "Atkinson Hyperlegible Next", fallback: "system-ui, sans-serif" },
} as const;

export type TextStyle = {
  font: keyof typeof font;
  size: number;
  lineHeight: number;
  weight: 400 | 500 | 600 | 700;
};

export const type = {
  hero: { font: "serif", size: 48, lineHeight: 58, weight: 500 },
  display: { font: "serif", size: 34, lineHeight: 42, weight: 500 },
  title1: { font: "serif", size: 28, lineHeight: 34, weight: 500 },
  title2: { font: "serif", size: 22, lineHeight: 28, weight: 600 },
  title3: { font: "serif", size: 19, lineHeight: 24, weight: 600 },
  title4: { font: "serif", size: 16, lineHeight: 20, weight: 600 },
  body: { font: "sans", size: 17, lineHeight: 24, weight: 400 },
  label: { font: "sans", size: 17, lineHeight: 22, weight: 600 },
  callout: { font: "sans", size: 15, lineHeight: 20, weight: 400 },
  footnote: { font: "sans", size: 13, lineHeight: 18, weight: 400 },
  caption: { font: "sans", size: 12, lineHeight: 16, weight: 600 },
} as const satisfies Record<string, TextStyle>;

export const maxFontSizeMultiplier = 2;

export const space = {
  none: 0,
  xxs: 4,
  xs: 8,
  sm: 12,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
  xxxl: 64,
} as const;

export const radius = {
  cover: 2,
  chip: 6,
  control: 10,
  card: 14,
  sheet: 24,
  pill: 999,
} as const;

export const size = {
  target: { ios: 44, android: 48, web: 24, webPrimary: 44 },
  control: 48,
  icon: { small: 20, regular: 24 },
  iconStroke: 1.75,
  progress: 4,
  cover: {
    thumb: { width: 48, height: 72 },
    row: { width: 72, height: 108 },
    shelf: { width: 104, height: 156 },
    detail: { width: 160, height: 240 },
  },
  coverAspect: 2 / 3,
  readingMeasure: { min: 45, max: 75 },
  page: 1200,
} as const;

export type Shadow = { offsetY: number; blur: number; color: string };

export const elevation: Record<Mode, { raised: Shadow | null; overlay: Shadow | null }> = {
  light: {
    raised: { offsetY: 1, blur: 4, color: "#2A1E1224" },
    overlay: { offsetY: 8, blur: 24, color: "#2A1E1233" },
  },
  dark: { raised: null, overlay: null },
};

export type Bezier = readonly [number, number, number, number];

export const motion = {
  duration: { feedback: 100, exit: 200, enter: 250, screen: 300 },
  easing: {
    standard: [0.2, 0, 0, 1],
    enter: [0, 0, 0, 1],
    exit: [0.3, 0, 1, 1],
    emphasizedEnter: [0.05, 0.7, 0.1, 1],
    emphasizedExit: [0.3, 0, 0.8, 0.15],
  } satisfies Record<string, Bezier>,
  spring: {
    position: { damping: 20, stiffness: 240, mass: 1, overshootClamping: false },
    fade: { damping: 30, stiffness: 300, mass: 1, overshootClamping: true },
  },
} as const;
