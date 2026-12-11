import { releaseFromTag, releaseOf } from "../version";

describe("releaseFromTag", () => {
  it("takes the app version from a mobile release tag", () => {
    expect(releaseFromTag("mobile-v1.2.3").version).toBe("1.2.3");
  });

  it("derives a build number that grows with every version", () => {
    expect(releaseFromTag("mobile-v1.2.3").buildNumber).toBe(10203);
    expect(releaseFromTag("mobile-v1.10.0").buildNumber).toBe(11000);
    expect(releaseFromTag("mobile-v2.0.0").buildNumber).toBe(20000);
  });

  it.each(["v1.2.3", "web-v1.2.3", "mobile-v1.2", "mobile-v1.2.3-rc.1", "mobile-v01.2.3", "mobile-v0.0.0"])(
    "rejects %s, which is not a store version",
    (tag) => {
      expect(() => releaseFromTag(tag)).toThrow(`${tag} is not a release tag like mobile-v1.2.3`);
    },
  );

  it("rejects minor and patch numbers above 99, which would break build number order", () => {
    expect(() => releaseFromTag("mobile-v1.100.0")).toThrow("minor and patch must be 99 or less");
    expect(() => releaseFromTag("mobile-v1.0.100")).toThrow("minor and patch must be 99 or less");
  });
});

describe("releaseOf", () => {
  it("gives the same build number as the tag of that version", () => {
    expect(releaseOf("1.2.3")).toEqual({ version: "1.2.3", buildNumber: 10203 });
  });

  it("rejects versions the stores would not accept", () => {
    expect(() => releaseOf("1.2.3-rc.1")).toThrow("1.2.3-rc.1 is not a version like 1.2.3");
  });
});
