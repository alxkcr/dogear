import { createHash, randomBytes } from "node:crypto";

export enum CryptoDigestAlgorithm {
  SHA256 = "SHA-256",
}

export function getRandomBytes(byteCount: number) {
  return new Uint8Array(randomBytes(byteCount));
}

export async function digestStringAsync(_algorithm: CryptoDigestAlgorithm, data: string) {
  return createHash("sha256").update(data, "utf8").digest("hex");
}
