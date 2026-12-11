import { useEffect, useState } from "react";

const SHOW_AFTER_MS = 1000;

export function useShowAfterDelay() {
  const [visible, setVisible] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setVisible(true), SHOW_AFTER_MS);
    return () => clearTimeout(timer);
  }, []);
  return visible;
}
