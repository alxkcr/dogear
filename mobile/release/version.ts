export type Release = { version: string; buildNumber: number };

const TAG_PREFIX = "mobile-v";
const VERSION = /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$/;

export function releaseFromTag(tag: string): Release {
  try {
    if (!tag.startsWith(TAG_PREFIX)) {
      throw new Error(`it does not start with ${TAG_PREFIX}`);
    }
    return releaseOf(tag.slice(TAG_PREFIX.length));
  } catch (error) {
    throw new Error(`${tag} is not a release tag like ${TAG_PREFIX}1.2.3: ${(error as Error).message}`);
  }
}

export function releaseOf(version: string): Release {
  const match = VERSION.exec(version);
  if (!match) {
    throw new Error(`${version} is not a version like 1.2.3`);
  }
  const [major, minor, patch] = match.slice(1).map(Number) as [number, number, number];
  if (minor > 99 || patch > 99) {
    throw new Error("minor and patch must be 99 or less");
  }
  const buildNumber = major * 10_000 + minor * 100 + patch;
  if (buildNumber === 0) {
    throw new Error("the version must be above 0.0.0");
  }
  return { version, buildNumber };
}
