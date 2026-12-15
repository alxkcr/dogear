import { useEffect, useState } from "react";
import { appleAvailable, googleConfigured, PROVIDERS, type Provider } from "./providers";

function useAppleAvailable() {
  const [available, setAvailable] = useState(false);
  useEffect(() => {
    let mounted = true;
    appleAvailable()
      .then((value) => mounted && setAvailable(value))
      .catch(() => undefined);
    return () => {
      mounted = false;
    };
  }, []);
  return available;
}

export function useProviders(): Provider[] {
  const apple = useAppleAvailable();
  return PROVIDERS.filter((provider) => (provider === "apple" ? apple : googleConfigured));
}
