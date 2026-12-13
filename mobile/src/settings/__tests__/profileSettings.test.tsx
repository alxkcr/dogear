import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { Linking } from "react-native";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { peekSecureStore, setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const ada = {
  displayName: "Ada",
  email: "ada@example.com",
  emailVerified: true,
  favoriteGenres: ["FANTASY", "POETRY"],
  visibility: "PRIVATE",
};
const UNEXPECTED_DE = "Bei Dogear ist etwas schiefgelaufen. Versuch es gleich noch einmal.";

function serveProfile(overrides: Partial<typeof ada> = {}) {
  let profile = { ...ada, ...overrides };
  const patches: unknown[] = [];
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.patch(`${API}/me`, async ({ request }) => {
      const changes = (await request.json()) as Partial<typeof ada>;
      patches.push(changes);
      profile = { ...profile, ...changes };
      return HttpResponse.json(profile);
    }),
  );
  return patches;
}

function failWith(status: number) {
  return HttpResponse.json({ status }, { status });
}

async function signedInAt(url: string) {
  await setItemAsync("dogear.session", JSON.stringify(tokens));
  await renderAt(url);
}

async function fill(label: string, value: string) {
  await fireEvent.changeText(screen.getByLabelText(label), value);
}

describe("the public profile switch", () => {
  it("makes the profile public and private again", async () => {
    const patches = serveProfile();
    await signedInAt("/profile");

    const toggle = await screen.findByRole("switch", { name: "Public profile" });
    expect(toggle).not.toBeChecked();

    await fireEvent(toggle, "valueChange", true);

    expect(await screen.findByRole("switch", { name: "Public profile", checked: true })).toBeOnTheScreen();
    expect(patches).toEqual([{ visibility: "PUBLIC" }]);

    await fireEvent(screen.getByRole("switch", { name: "Public profile" }), "valueChange", false);

    expect(await screen.findByRole("switch", { name: "Public profile", checked: false })).toBeOnTheScreen();
    expect(patches).toEqual([{ visibility: "PUBLIC" }, { visibility: "PRIVATE" }]);
  });

  it("asks for a confirmed email first and stays private", async () => {
    serveProfile({ emailVerified: false });
    server.use(
      http.patch(`${API}/me`, () =>
        HttpResponse.json(
          { type: "https://api.usedogear.com/problems/email-not-verified", status: 403 },
          { status: 403 },
        ),
      ),
    );
    await signedInAt("/profile");

    await fireEvent(await screen.findByRole("switch", { name: "Public profile" }), "valueChange", true);

    expect(await screen.findByText("Confirm your email before making your profile public.")).toBeOnTheScreen();
    expect(screen.getByRole("switch", { name: "Public profile" })).not.toBeChecked();
  });

  it("says in German when the change didn’t go through", async () => {
    await act(() => i18n.changeLanguage("de"));
    serveProfile();
    server.use(http.patch(`${API}/me`, () => failWith(500)));
    await signedInAt("/profile");

    await fireEvent(await screen.findByRole("switch", { name: "Öffentliches Profil" }), "valueChange", true);

    expect(await screen.findByText(UNEXPECTED_DE)).toBeOnTheScreen();
    expect(screen.getByRole("switch", { name: "Öffentliches Profil" })).not.toBeChecked();
  });
});

describe("editing the profile", () => {
  it("saves a new name and favorite genres and shows the name on the profile", async () => {
    const patches = serveProfile();
    await signedInAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Edit profile" }));
    expect(await screen.findByLabelText("Name")).toHaveDisplayValue("Ada");
    expect(screen.getByRole("checkbox", { name: "Fantasy" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Poetry" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Mystery" })).not.toBeChecked();

    await fill("Name", " Ada Lovelace ");
    await fireEvent.press(screen.getByRole("checkbox", { name: "Mystery" }));
    await fireEvent.press(screen.getByRole("checkbox", { name: "Poetry" }));
    await fireEvent.press(screen.getByRole("button", { name: "Save profile" }));

    expect(await screen.findByRole("header", { name: "Ada Lovelace" })).toBeOnTheScreen();
    expect(patches).toEqual([{ displayName: "Ada Lovelace", favoriteGenres: ["FANTASY", "MYSTERY"] }]);
  });

  it("asks for a name before saving", async () => {
    const patches = serveProfile();
    await signedInAt("/edit-profile");

    await screen.findByLabelText("Name");
    await fill("Name", "  ");
    await fireEvent.press(screen.getByRole("button", { name: "Save profile" }));

    expect(await screen.findByText("Enter a name.")).toBeOnTheScreen();
    expect(patches).toEqual([]);
  });

  it("keeps the form and says in German when saving didn’t work", async () => {
    await act(() => i18n.changeLanguage("de"));
    serveProfile();
    server.use(http.patch(`${API}/me`, () => failWith(500)));
    await signedInAt("/edit-profile");

    await screen.findByLabelText("Name");
    await fill("Name", "Ada Lovelace");
    await fireEvent.press(screen.getByRole("checkbox", { name: "Krimi" }));
    await fireEvent.press(screen.getByRole("button", { name: "Profil speichern" }));

    expect(await screen.findByText(UNEXPECTED_DE)).toBeOnTheScreen();
    expect(screen.getByLabelText("Name")).toHaveDisplayValue("Ada Lovelace");
    expect(screen.getByRole("checkbox", { name: "Krimi" })).toBeChecked();
  });

  it("offers to try again when the profile doesn’t load", async () => {
    let failing = true;
    server.use(http.get(`${API}/me`, () => (failing ? failWith(500) : HttpResponse.json(ada))));
    await signedInAt("/edit-profile");

    expect(await screen.findByText("Couldn’t load your profile.")).toBeOnTheScreen();
    failing = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByLabelText("Name")).toHaveDisplayValue("Ada");
  });
});

describe("changing the password", () => {
  it("changes the password and stays logged in with fresh tokens", async () => {
    serveProfile();
    const changes: unknown[] = [];
    const logins: unknown[] = [];
    server.use(
      http.put(`${API}/me/password`, async ({ request }) => {
        changes.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
      http.post(`${API}/auth/login`, async ({ request }) => {
        logins.push(await request.json());
        return HttpResponse.json({ ...tokens, accessToken: "access-2", refreshToken: "refresh-2" });
      }),
    );
    await signedInAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Change password" }));
    await screen.findByLabelText("Current password");
    await fill("Current password", "quiet-lantern-47");
    await fill("New password", "amber-harbor-92");
    await fireEvent.press(screen.getByRole("button", { name: "Change password" }));

    expect(await screen.findByText("Password changed. Other devices need to log in again.")).toBeOnTheScreen();
    expect(changes).toEqual([{ currentPassword: "quiet-lantern-47", newPassword: "amber-harbor-92" }]);
    expect(logins).toEqual([{ email: "ada@example.com", password: "amber-harbor-92" }]);
    expect(JSON.parse(peekSecureStore("dogear.session") ?? "{}")).toEqual({
      accessToken: "access-2",
      refreshToken: "refresh-2",
    });

    await fireEvent.press(screen.getByRole("button", { name: "Back to profile" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
  });

  it("points at the current password when it doesn’t match, and keeps what was typed", async () => {
    serveProfile();
    server.use(http.put(`${API}/me/password`, () => failWith(403)));
    await signedInAt("/change-password");

    await screen.findByLabelText("Current password");
    await fill("Current password", "not-my-password");
    await fill("New password", "amber-harbor-92");
    await fireEvent.press(screen.getByRole("button", { name: "Change password" }));

    expect(
      await screen.findByText("That doesn’t match your current password. Check it and try again."),
    ).toBeOnTheScreen();
    expect(screen.getByLabelText("Current password")).toHaveDisplayValue("not-my-password");
    expect(screen.getByLabelText("New password")).toHaveDisplayValue("amber-harbor-92");
  });

  it("asks for both passwords before sending anything", async () => {
    serveProfile();
    let requests = 0;
    server.use(
      http.put(`${API}/me/password`, () => {
        requests += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    await signedInAt("/change-password");

    await screen.findByLabelText("Current password");
    await fill("New password", "short");
    await fireEvent.press(screen.getByRole("button", { name: "Change password" }));

    expect(await screen.findByText("Enter your current password.")).toBeOnTheScreen();
    expect(screen.getByText("Choose a password with at least 12 characters.")).toBeOnTheScreen();
    expect(requests).toBe(0);
  });

  it("explains in German why the server rejects a new password", async () => {
    await act(() => i18n.changeLanguage("de"));
    serveProfile();
    server.use(
      http.put(`${API}/me/password`, () =>
        HttpResponse.json(
          {
            type: "https://api.usedogear.com/problems/validation",
            status: 400,
            errors: [{ field: "newPassword", message: "is too common" }],
          },
          { status: 400 },
        ),
      ),
    );
    await signedInAt("/change-password");

    await screen.findByLabelText("Aktuelles Passwort");
    await fill("Aktuelles Passwort", "quiet-lantern-47");
    await fill("Neues Passwort", "password1234");
    await fireEvent.press(screen.getByRole("button", { name: "Passwort ändern" }));

    expect(
      await screen.findByText("Dieses Passwort ist zu verbreitet. Wähl eins, das schwerer zu erraten ist."),
    ).toBeOnTheScreen();
  });
});

describe("deleting the account", () => {
  function serveDeletion(status = 204) {
    const deletions: (string | null)[] = [];
    server.use(
      http.delete(`${API}/me`, ({ request }) => {
        deletions.push(request.headers.get("Authorization"));
        return status === 204 ? new HttpResponse(null, { status }) : failWith(status);
      }),
    );
    return deletions;
  }

  it("names what is lost, deletes only after confirming and leaves a guest behind", async () => {
    serveProfile();
    const deletions = serveDeletion();
    await signedInAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Delete account" }));

    expect(await screen.findByRole("header", { name: "Delete your account?" })).toBeOnTheScreen();
    expect(
      screen.getByText(
        "Your profile, your shelf, your reading history and your reviews are removed for good. This can’t be undone.",
      ),
    ).toBeOnTheScreen();
    expect(await screen.findByText("Logged in as ada@example.com")).toBeOnTheScreen();
    expect(deletions).toEqual([]);

    await fireEvent.press(screen.getByRole("button", { name: "Delete account" }));

    expect(await screen.findByRole("header", { name: "Account deleted" })).toBeOnTheScreen();
    expect(deletions).toEqual(["Bearer access-1"]);
    expect(peekSecureStore("dogear.session")).toBeNull();

    await fireEvent.press(screen.getByRole("button", { name: "Search books" }));

    expect(await screen.findByText("Find a book")).toBeOnTheScreen();
  });

  it("keeps the account when the reader backs out", async () => {
    serveProfile();
    const deletions = serveDeletion();
    await signedInAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Delete account" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Keep account" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(deletions).toEqual([]);
    expect(peekSecureStore("dogear.session")).not.toBeNull();
  });

  it("says in German when deleting didn’t work and stays logged in", async () => {
    await act(() => i18n.changeLanguage("de"));
    serveProfile();
    serveDeletion(500);
    await signedInAt("/delete-account");

    expect(await screen.findByRole("header", { name: "Konto löschen?" })).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Konto löschen" }));

    expect(await screen.findByText(UNEXPECTED_DE)).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Konto behalten" })).toBeOnTheScreen();
    expect(peekSecureStore("dogear.session")).not.toBeNull();
  });

  it("still leads to deleting the account when the profile doesn’t load", async () => {
    server.use(http.get(`${API}/me`, () => failWith(500)));
    const deletions = serveDeletion();
    await signedInAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Delete account" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Delete account" }));

    expect(await screen.findByRole("header", { name: "Account deleted" })).toBeOnTheScreen();
    expect(deletions).toEqual(["Bearer access-1"]);
  });

  it("invites a guest to log in instead of offering to delete anything", async () => {
    await renderAt("/delete-account");

    expect(await screen.findByText("Your reading, saved")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Delete account" })).toBeNull();
  });
});

describe("about Dogear", () => {
  afterEach(() => {
    jest.restoreAllMocks();
  });

  it("shows guests the app version and the open-source licenses", async () => {
    jest.spyOn(Linking, "openURL").mockResolvedValue(undefined);
    await renderAt("/profile");

    expect(await screen.findByText("Version 1.0.0")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("link", { name: "Open-source licenses" }));
    await fireEvent.press(await screen.findByRole("link", { name: "react-native, MIT" }));

    expect(Linking.openURL).toHaveBeenCalledWith("https://www.npmjs.com/package/react-native");
  });
});
