import type { ColorValue } from "react-native";
import Svg, { Circle, Path } from "react-native-svg";
import { useUnistyles } from "react-native-unistyles";

const paths = {
  reading: ["M12 6.5c-1.8-1.3-4.3-2-7.5-2v13c3.2 0 5.7.7 7.5 2 1.8-1.3 4.3-2 7.5-2v-13c-3.2 0-5.7.7-7.5 2zM12 6.5v13"],
  search: ["M15.5 15.5 20 20"],
  shelf: ["M4.5 4.5h3.5v15H4.5zM10 4.5h3.5v15H10zM15.3 5.4l3.2-.9 3 14.6-3.2.9zM10 8h3.5M4.5 16h3.5"],
  discover: ["m15.2 8.8-1.9 4.5-4.5 1.9 1.9-4.5z"],
  profile: ["M5 19.5c1.2-3.2 3.8-4.8 7-4.8s5.8 1.6 7 4.8"],
  star: ["m12 3.8 2.5 5.2 5.6.7-4.1 3.9 1 5.6-5-2.7-5 2.7 1-5.6-4.1-3.9 5.6-.7z"],
  check: ["m5 12.5 4.5 4.5L19 7.5"],
  down: ["m6 9.5 6 6 6-6"],
  right: ["m9.5 6 6 6-6 6"],
  close: ["M6 6l12 12M18 6 6 18"],
  alert: ["M12 7.5V13M12 16.2v.3"],
  barcode: [
    "M3.5 8V5.5a2 2 0 0 1 2-2H8M16 3.5h2.5a2 2 0 0 1 2 2V8M20.5 16v2.5a2 2 0 0 1-2 2H16M8 20.5H5.5a2 2 0 0 1-2-2V16",
    "M8 8.5v7M11 8.5v7M13.5 8.5v7M16 8.5v7",
  ],
  globe: [
    "M3.5 12h17M12 3.5c2.3 2.4 3.4 5.2 3.4 8.5s-1.1 6.1-3.4 8.5c-2.3-2.4-3.4-5.2-3.4-8.5s1.1-6.1 3.4-8.5z",
  ],
  more: ["M5.5 11.5a.5.5 0 1 0 0 1a.5.5 0 0 0 0-1zM12 11.5a.5.5 0 1 0 0 1a.5.5 0 0 0 0-1zM18.5 11.5a.5.5 0 1 0 0 1a.5.5 0 0 0 0-1z"],
  mail: ["M4 6h16v12H4zM4.5 6.5l7.5 6 7.5-6"],
} as const;

const circles: Partial<Record<IconName, { cx: number; cy: number; r: number }>> = {
  search: { cx: 10.5, cy: 10.5, r: 6.5 },
  discover: { cx: 12, cy: 12, r: 8.5 },
  profile: { cx: 12, cy: 8.5, r: 3.5 },
  alert: { cx: 12, cy: 12, r: 8.5 },
  globe: { cx: 12, cy: 12, r: 8.5 },
};

export type IconName = keyof typeof paths;

type Props = {
  name: IconName;
  color: ColorValue;
  size?: "small" | "regular";
  filled?: boolean;
};

export function Icon({ name, color, size = "regular", filled = false }: Props) {
  const { theme } = useUnistyles();
  const side = theme.size.icon[size];
  const circle = circles[name];
  return (
    <Svg
      width={side}
      height={side}
      viewBox="0 0 24 24"
      fill={filled ? color : "none"}
      stroke={color}
      strokeWidth={theme.size.iconStroke}
      strokeLinecap="round"
      strokeLinejoin="round"
      accessible={false}
      importantForAccessibility="no-hide-descendants"
    >
      {circle ? <Circle {...circle} /> : null}
      {paths[name].map((d) => (
        <Path key={d} d={d} />
      ))}
    </Svg>
  );
}
