import { bookPath, profilePath, resetPasswordPath, verifyEmailPath } from "../i18n/language";
import { appId, appLinkIdentity } from "./config";

const APP_PATHS = [verifyEmailPath("en"), resetPasswordPath("en"), bookPath("en", "*"), profilePath("en", "*")];

export function appleAppSiteAssociation() {
  const { appleTeamId } = appLinkIdentity();
  return {
    applinks: {
      details: [
        {
          appIDs: [`${appleTeamId}.${appId}`],
          components: APP_PATHS.map((path) => ({ "/": path })),
        },
      ],
    },
  };
}

export function assetLinks() {
  const { androidCertificateFingerprints } = appLinkIdentity();
  return [
    {
      relation: ["delegate_permission/common.handle_all_urls"],
      target: {
        namespace: "android_app",
        package_name: appId,
        sha256_cert_fingerprints: androidCertificateFingerprints,
      },
    },
  ];
}

export function associationFile(body: unknown) {
  return new Response(JSON.stringify(body), {
    headers: { "Content-Type": "application/json", "Cache-Control": "public, max-age=3600" },
  });
}
