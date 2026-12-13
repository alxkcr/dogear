import type { APIRoute } from "astro";
import { appleAppSiteAssociation, associationFile } from "../../lib/appLinks";

export const GET: APIRoute = () => associationFile(appleAppSiteAssociation());
