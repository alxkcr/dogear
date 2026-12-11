import { act, fireEvent, screen, waitFor } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { AccessibilityInfo, AppState, type AppStateStatus, Linking } from "react-native";
import i18n from "../../i18n";
import { cameraPermission } from "../../../test/camera";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

jest.mock("expo-camera", () => jest.requireActual("../../../test/camera"));

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const DUNE_ISBN = "9780441172719";

const dune = {
  id: DUNE_ID,
  openLibraryKey: "/works/OL893415W",
  title: "Dune",
  authors: [{ name: "Frank Herbert" }],
};

function serveLookup(isbn: string, respond: () => Response | Promise<Response>) {
  const lookups: string[] = [];
  server.use(
    http.get(`${API}/books/isbn/:isbn`, ({ params }) => {
      lookups.push(String(params.isbn));
      return params.isbn === isbn ? respond() : HttpResponse.json({}, { status: 404 });
    }),
    http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
    http.get(`${API}/books/${DUNE_ID}/editions`, () =>
      HttpResponse.json({ content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } }),
    ),
  );
  return lookups;
}

async function scan(data: string, type = "ean13") {
  await fireEvent(screen.getByTestId("camera"), "barcodeScanned", { type, data });
}

beforeEach(() => cameraPermission.reset());
afterEach(() => jest.restoreAllMocks());

describe("ScanScreen", () => {
  it("opens from Search", async () => {
    await renderAt("/search");

    await fireEvent.press(screen.getByRole("button", { name: "Scan a barcode" }));

    expect(await screen.findByTestId("camera")).toBeOnTheScreen();
  });

  it("opens the book whose ISBN barcode was scanned", async () => {
    serveLookup(DUNE_ISBN, () => HttpResponse.json({ isbn: DUNE_ISBN, book: dune, edition: { isbn13: DUNE_ISBN } }));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
  });

  it("says it is looking up while the book is fetched from Open Library, then opens it", async () => {
    let imported: () => void = () => {};
    const importing = new Promise<void>((resolve) => (imported = resolve));
    serveLookup(DUNE_ISBN, async () => {
      await importing;
      return HttpResponse.json({ isbn: DUNE_ISBN, book: dune, edition: { isbn13: DUNE_ISBN } });
    });
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    const announce = jest.spyOn(AccessibilityInfo, "announceForAccessibility");
    expect(await screen.findByText("Looking up ISBN 9780441172719", {}, { timeout: 2000 })).toBeOnTheScreen();
    expect(announce).toHaveBeenCalledWith("Looking up ISBN 9780441172719");
    imported();
    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
  });

  it("looks up a barcode once while the camera keeps reading it", async () => {
    const lookups = serveLookup(DUNE_ISBN, () => HttpResponse.json({ isbn: DUNE_ISBN, book: dune }));
    await renderAt("/scan");
    const camera = screen.getByTestId("camera");

    await act(async () => {
      for (let read = 0; read < 3; read++) {
        camera.props.onBarcodeScanned({ type: "ean13", data: DUNE_ISBN });
      }
    });

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(lookups).toEqual([DUNE_ISBN]);
  });

  it("says when no book has the scanned ISBN and lets the reader scan again", async () => {
    const lookups = serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 404 }));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    expect(await screen.findByRole("header", { name: "No book with ISBN 9780441172719" })).toBeOnTheScreen();
    expect(lookups).toEqual([DUNE_ISBN]);
    await fireEvent.press(screen.getByRole("button", { name: "Scan again" }));
    expect(screen.getByTestId("camera")).toBeOnTheScreen();
  });

  it("tells screen reader users when no book has the scanned ISBN", async () => {
    const announce = jest.spyOn(AccessibilityInfo, "announceForAccessibility");
    serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 404 }));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    await waitFor(() => expect(announce).toHaveBeenCalledWith("No book with ISBN 9780441172719"));
  });

  it("tells screen reader users when the lookup fails", async () => {
    const announce = jest.spyOn(AccessibilityInfo, "announceForAccessibility");
    serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 503 }));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    await waitFor(() => expect(announce).toHaveBeenCalledWith("Couldn’t look up this ISBN"));
  });

  it("offers a title search when no book has the scanned ISBN", async () => {
    serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 404 }));
    await renderAt("/scan");

    await scan(DUNE_ISBN);
    await fireEvent.press(await screen.findByRole("button", { name: "Search books" }));

    expect(screen.getByLabelText("Search books")).toBeOnTheScreen();
  });

  it("shows an error with a retry when the lookup fails", async () => {
    let fail = true;
    serveLookup(DUNE_ISBN, () =>
      fail ? HttpResponse.json({}, { status: 503 }) : HttpResponse.json({ isbn: DUNE_ISBN, book: dune }),
    );
    await renderAt("/scan");

    await scan(DUNE_ISBN);
    expect(await screen.findByRole("header", { name: "Couldn’t look up this ISBN" })).toBeOnTheScreen();
    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
  });

  it("ignores barcodes that aren't ISBNs and says what to look for", async () => {
    const lookups = serveLookup(DUNE_ISBN, () => HttpResponse.json({ isbn: DUNE_ISBN, book: dune }));
    await renderAt("/scan");

    await scan("4006381333931");

    expect(screen.getByText("This barcode isn’t an ISBN. Book barcodes start with 978 or 979.")).toBeOnTheScreen();
    expect(screen.getByTestId("camera")).toBeOnTheScreen();
    expect(lookups).toEqual([]);
  });

  it("asks for the camera when the scanner opens", async () => {
    cameraPermission.undetermined({ answer: "grant" });
    await renderAt("/scan");

    expect(await screen.findByTestId("camera")).toBeOnTheScreen();
    expect(cameraPermission.requests).toBe(1);
  });

  it("links to Settings when camera access is denied", async () => {
    const openSettings = jest.spyOn(Linking, "openSettings").mockResolvedValue();
    cameraPermission.undetermined({ answer: "deny" });
    await renderAt("/scan");

    expect(await screen.findByRole("header", { name: "Camera access is off" })).toBeOnTheScreen();
    expect(screen.queryByTestId("camera")).not.toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Open Settings" }));
    expect(openSettings).toHaveBeenCalled();
  });

  it("opens the camera when the reader comes back from Settings with access turned on", async () => {
    const listeners: ((state: AppStateStatus) => void)[] = [];
    jest.spyOn(AppState, "addEventListener").mockImplementation((_, listener) => {
      listeners.push(listener);
      return { remove: () => {} };
    });
    cameraPermission.denied();
    await renderAt("/scan");
    await screen.findByRole("button", { name: "Open Settings" });

    cameraPermission.grantInSettings();
    await act(async () => listeners.forEach((listener) => listener("active")));

    expect(await screen.findByTestId("camera")).toBeOnTheScreen();
  });

  it("asks again when the system still allows it", async () => {
    cameraPermission.denied({ canAskAgain: true });
    await renderAt("/scan");

    await fireEvent.press(await screen.findByRole("button", { name: "Allow camera access" }));

    expect(cameraPermission.requests).toBe(1);
  });

  it("offers a title search when camera access is denied", async () => {
    cameraPermission.denied();
    await renderAt("/scan");

    await fireEvent.press(await screen.findByRole("button", { name: "Search books" }));

    expect(screen.getByLabelText("Search books")).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 404 }));
    await act(() => i18n.changeLanguage("de"));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    expect(await screen.findByRole("header", { name: "Kein Buch mit der ISBN 9780441172719" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Erneut scannen" })).toBeOnTheScreen();
  });

  it("speaks German when the lookup fails", async () => {
    serveLookup(DUNE_ISBN, () => HttpResponse.json({}, { status: 503 }));
    await act(() => i18n.changeLanguage("de"));
    await renderAt("/scan");

    await scan(DUNE_ISBN);

    expect(await screen.findByRole("header", { name: "ISBN konnte nicht nachgeschlagen werden" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Noch einmal versuchen" })).toBeOnTheScreen();
  });
});
