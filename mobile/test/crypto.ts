import { createHash, randomBytes } from "node:crypto";

export enum CryptoDigestAlgorithm {
  SHA256 = "SHA-256",
}

export enum CryptoEncoding {
  HEX = "hex",
  BASE64 = "base64",
}

export function getRandomBytes(byteCount: number) {
  return new Uint8Array(randomBytes(byteCount));
}

export async function digestStringAsync(algorithm: CryptoDigestAlgorithm, data: string) {
  if (algorithm !== CryptoDigestAlgorithm.SHA256) {
    throw new Error(`Unsupported digest ${algorithm}`);
  }
  return createHash("sha256").update(data, "utf8").digest("hex");
}
