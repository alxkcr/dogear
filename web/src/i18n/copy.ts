import type { Language } from "./language";

interface Copy {
  locale: string;
  switchTo: { language: Language; label: string };
  homeLabel: string;
  skipToContent: string;
  title: string;
  description: string;
  socialImageAlt: string;
  headline: string;
  lead: string;
  storesLabel: string;
  appStore: { prefix: string; name: string };
  playStore: { prefix: string; name: string };
  coversLabel: string;
  coverAlt: (title: string, authors: string) => string;
  scan: { heading: string; body: string };
  tabs: { heading: string; items: { name: string; body: string }[] };
  source: { heading: string; body: string; link: string };
  footer: { openLibrary: string; source: string; impressum: string; privacy: string };
  verifyEmail: {
    title: string;
    description: string;
    ask: { heading: string; body: string; action: string };
    confirmed: { heading: string; body: string };
    invalid: { heading: string; body: string };
    unavailable: { heading: string; body: string; action: string };
  };
  share: {
    openInApp: string;
    noApp: string;
    coverAlt: (title: string) => string;
    byline: (title: string, authors: string) => string;
    rating: (rating: string, count: number) => string;
    noReviews: string;
    firstPublished: (year: number) => string;
    bookNotFound: { title: string; heading: string; body: string };
    bookUnavailable: { title: string; heading: string; body: string };
    profileTitle: (name: string) => string;
    profileDescription: (name: string) => string;
    readingNow: (titles: string) => string;
    booksReadIn: (count: number, year: number) => string;
    yearCount: (count: number, year: number) => string;
    yearsHeading: string;
    shelves: Record<"WANT_TO_READ" | "READING" | "READ" | "DID_NOT_FINISH", string>;
    emptyShelves: string;
    profileNotFound: { title: string; heading: string; body: string };
    profileUnavailable: { title: string; heading: string; body: string };
  };
  resetPassword: {
    title: string;
    description: string;
    heading: string;
    body: string;
    noApp: string;
  };
  legal: {
    updated: string;
    email: string;
    phone: string;
    impressum: LegalPageCopy;
    privacy: LegalPageCopy;
  };
}

interface LegalPageCopy {
  title: string;
  heading: string;
  description: string;
}

const en: Copy = {
  locale: "en_US",
  switchTo: { language: "de", label: "Deutsch" },
  homeLabel: "Dogear home",
  skipToContent: "Skip to content",
  title: "Dogear: the page you’re on in every book",
  description:
    "Dogear keeps your shelf, the page you reached in each book and your reviews on your phone. For iPhone and Android.",
  socialImageAlt: "The Dogear logo, the line “Know the page you’re on in every book.” and three book covers",
  headline: "Know the page you’re on in every book.",
  lead: "Dogear keeps your shelf, the page you reached and your reviews on your phone. Search the Open Library catalog, or scan the barcode on the book in your hands.",
  storesLabel: "Get the app",
  appStore: { prefix: "Download on the", name: "App Store" },
  playStore: { prefix: "Get it on", name: "Google Play" },
  coversLabel: "Classics in the catalog",
  coverAlt: (title, authors) => (authors ? `${title} by ${authors}` : title),
  scan: {
    heading: "Scan the barcode, get that edition",
    body: "Point the camera at the back cover. Dogear finds the edition with its page count, so your progress adds up.",
  },
  tabs: {
    heading: "In the app",
    items: [
      { name: "Reading", body: "The books you’re currently reading, with the page you reached. Updating it takes one tap." },
      { name: "Search", body: "Results as you type, filters for genre and language, and the barcode scanner." },
      { name: "Shelf", body: "Every book you want to read, are reading, have read or put down unfinished." },
      { name: "Discover", body: "Recommendations based on the books you rated well and the genres you like." },
      { name: "Profile", body: "Your reviews, your settings and, if you want one, a public profile." },
    ],
  },
  source: {
    heading: "Open source",
    body: "The app, this website and the API are on GitHub under the Apache 2.0 license.",
    link: "Read the source on GitHub",
  },
  footer: {
    openLibrary: "Book data and covers from Open Library",
    source: "Source on GitHub",
    impressum: "Legal notice",
    privacy: "Privacy policy",
  },
  verifyEmail: {
    title: "Confirm your email · Dogear",
    description: "Confirm the email address of your Dogear account.",
    ask: {
      heading: "Confirm your email",
      body: "Confirm the email address of your Dogear account here. After that you can write reviews and recover your account if you forget your password.",
      action: "Confirm email",
    },
    confirmed: {
      heading: "Email confirmed",
      body: "You can now write reviews and recover your account if you forget your password. Close this page and go back to the Dogear app.",
    },
    invalid: {
      heading: "This link doesn’t work",
      body: "It has expired, was already used or is incomplete. To get a new one, open Profile in the Dogear app and tap “Resend email”.",
    },
    unavailable: {
      heading: "Couldn’t confirm your email",
      body: "Dogear can’t be reached right now. Your link still works: try again in a moment.",
      action: "Try again",
    },
  },
  share: {
    openInApp: "Open in Dogear",
    noApp: "Don’t have Dogear yet? Get the app:",
    coverAlt: (title) => `Cover of ${title}`,
    byline: (title, authors) => (authors ? `${title} by ${authors}` : title),
    rating: (rating, count) => `Rated ${rating} from ${count} ${count === 1 ? "review" : "reviews"}`,
    noReviews: "No reviews yet",
    firstPublished: (year) => `First published ${year}`,
    bookNotFound: {
      title: "Book not found · Dogear",
      heading: "Couldn’t find this book",
      body: "The link may be incomplete. Search for the book by title in the Dogear app.",
    },
    bookUnavailable: {
      title: "Couldn’t load this book · Dogear",
      heading: "Couldn’t load this book",
      body: "Dogear can’t be reached right now. The link still works: try again in a moment.",
    },
    profileTitle: (name) => `${name}’s shelves on Dogear`,
    profileDescription: (name) => `The books ${name} wants to read, is reading and has read.`,
    readingNow: (titles) => `Reading ${titles}.`,
    booksReadIn: (count, year) => `${count} ${count === 1 ? "book" : "books"} read in ${year}.`,
    yearCount: (count, year) => `${year}: ${count} ${count === 1 ? "book" : "books"} read`,
    yearsHeading: "Books read each year",
    shelves: { WANT_TO_READ: "Want to read", READING: "Reading", READ: "Read", DID_NOT_FINISH: "Didn’t finish" },
    emptyShelves: "No books on these shelves yet.",
    profileNotFound: {
      title: "Profile not public · Dogear",
      heading: "This profile isn’t public",
      body: "Its owner keeps their shelves private, or the link is incomplete.",
    },
    profileUnavailable: {
      title: "Couldn’t load this profile · Dogear",
      heading: "Couldn’t load this profile",
      body: "Dogear can’t be reached right now. The link still works: try again in a moment.",
    },
  },
  resetPassword: {
    title: "Choose a new password · Dogear",
    description: "Finish resetting your Dogear password in the app.",
    heading: "Choose your new password in the app",
    body: "Open the link in the email on the device where the Dogear app is installed. The app opens and asks for your new password.",
    noApp: "Don’t have the app yet? Install it on your phone or tablet, then open the link in the email there again. It works for 24 hours after the email was sent.",
  },
  legal: {
    updated: "Last updated: December 2026",
    email: "Email",
    phone: "Phone",
    impressum: {
      title: "Legal notice (Impressum) · Dogear",
      heading: "Legal notice",
      description: "Who runs Dogear and how to reach the operator, as required by § 5 of the German Digital Services Act (DDG).",
    },
    privacy: {
      title: "Privacy policy · Dogear",
      heading: "Privacy policy",
      description:
        "What data the Dogear app and usedogear.com process, why, for how long, which services are involved and what rights you have.",
    },
  },
};

const de: Copy = {
  locale: "de_DE",
  switchTo: { language: "en", label: "English" },
  homeLabel: "Dogear Startseite",
  skipToContent: "Zum Inhalt springen",
  title: "Dogear: das Eselsohr für alle deine Bücher",
  description:
    "Dogear merkt sich dein Regal, die Seite, auf der du in jedem Buch bist, und deine Rezensionen. Für iPhone und Android.",
  socialImageAlt: "Das Dogear-Logo, der Satz „Das Eselsohr für alle deine Bücher.“ und drei Buchcover",
  headline: "Das Eselsohr für alle deine Bücher.",
  lead: "Dogear merkt sich dein Regal, die Seite, auf der du gerade bist, und deine Rezensionen. Such im Katalog von Open Library oder scann den Barcode des Buchs, das du in der Hand hast.",
  storesLabel: "App laden",
  appStore: { prefix: "Laden im", name: "App Store" },
  playStore: { prefix: "Jetzt bei", name: "Google Play" },
  coversLabel: "Klassiker im Katalog",
  coverAlt: (title, authors) => (authors ? `${title} von ${authors}` : title),
  scan: {
    heading: "Barcode scannen, Ausgabe finden",
    body: "Halt die Kamera auf die Rückseite. Dogear findet genau diese Ausgabe mit ihrer Seitenzahl, damit dein Fortschritt stimmt.",
  },
  tabs: {
    heading: "In der App",
    items: [
      { name: "Lesen", body: "Die Bücher, die du gerade liest, mit der Seite, auf der du bist. Einmal tippen, und sie ist aktuell." },
      { name: "Suche", body: "Treffer schon beim Tippen, Filter für Genre und Sprache und der Barcode-Scanner." },
      { name: "Regal", body: "Alles, was du lesen willst, gerade liest, gelesen oder abgebrochen hast." },
      { name: "Entdecken", body: "Empfehlungen nach den Büchern, die du gut bewertet hast, und deinen Lieblingsgenres." },
      { name: "Profil", body: "Deine Rezensionen, deine Einstellungen und auf Wunsch ein öffentliches Profil." },
    ],
  },
  source: {
    heading: "Offener Quellcode",
    body: "App, Website und API liegen auf GitHub, unter der Apache-2.0-Lizenz.",
    link: "Quellcode auf GitHub lesen",
  },
  footer: {
    openLibrary: "Buchdaten und Cover von Open Library",
    source: "Quellcode auf GitHub",
    impressum: "Impressum",
    privacy: "Datenschutzerklärung",
  },
  verifyEmail: {
    title: "E-Mail bestätigen · Dogear",
    description: "Bestätige die E-Mail-Adresse deines Dogear-Kontos.",
    ask: {
      heading: "E-Mail bestätigen",
      body: "Bestätige hier die E-Mail-Adresse deines Dogear-Kontos. Danach kannst du Rezensionen schreiben und dein Konto wiederherstellen, falls du dein Passwort vergisst.",
      action: "E-Mail bestätigen",
    },
    confirmed: {
      heading: "E-Mail-Adresse bestätigt",
      body: "Du kannst jetzt Rezensionen schreiben und dein Konto wiederherstellen, falls du dein Passwort vergisst. Schließ diese Seite und geh zurück in die Dogear-App.",
    },
    invalid: {
      heading: "Dieser Link funktioniert nicht",
      body: "Er ist abgelaufen, wurde schon benutzt oder ist unvollständig. Einen neuen bekommst du in der Dogear-App: Öffne dein Profil und tippe auf „E-Mail erneut senden“.",
    },
    unavailable: {
      heading: "E-Mail-Adresse konnte nicht bestätigt werden",
      body: "Dogear ist gerade nicht erreichbar. Dein Link gilt weiter: Versuch es gleich noch einmal.",
      action: "Noch einmal versuchen",
    },
  },
  share: {
    openInApp: "In Dogear öffnen",
    noApp: "Noch kein Dogear? Hol dir die App:",
    coverAlt: (title) => `Cover von ${title}`,
    byline: (title, authors) => (authors ? `${title} von ${authors}` : title),
    rating: (rating, count) => `Bewertet mit ${rating} aus ${count} ${count === 1 ? "Rezension" : "Rezensionen"}`,
    noReviews: "Noch keine Rezensionen",
    firstPublished: (year) => `Erstmals erschienen ${year}`,
    bookNotFound: {
      title: "Buch nicht gefunden · Dogear",
      heading: "Buch nicht gefunden",
      body: "Der Link ist vielleicht unvollständig. Such in der Dogear-App nach dem Titel.",
    },
    bookUnavailable: {
      title: "Buch konnte nicht geladen werden · Dogear",
      heading: "Buch konnte nicht geladen werden",
      body: "Dogear ist gerade nicht erreichbar. Der Link funktioniert weiter: Versuch es gleich noch einmal.",
    },
    profileTitle: (name) => `${name}${/[sßxz]$/i.test(name) ? "’" : "s"} Regal auf Dogear`,
    profileDescription: (name) => `Die Bücher, die ${name} lesen will, gerade liest und gelesen hat.`,
    readingNow: (titles) => `Liest gerade ${titles}.`,
    booksReadIn: (count, year) => `${year}: ${count} ${count === 1 ? "Buch" : "Bücher"} gelesen.`,
    yearCount: (count, year) => `${year}: ${count} ${count === 1 ? "Buch" : "Bücher"} gelesen`,
    yearsHeading: "Gelesene Bücher pro Jahr",
    shelves: { WANT_TO_READ: "Will ich lesen", READING: "Lese ich gerade", READ: "Gelesen", DID_NOT_FINISH: "Abgebrochen" },
    emptyShelves: "Noch keine Bücher im Regal.",
    profileNotFound: {
      title: "Profil nicht öffentlich · Dogear",
      heading: "Dieses Profil ist nicht öffentlich",
      body: "Das Regal ist privat, oder der Link ist unvollständig.",
    },
    profileUnavailable: {
      title: "Profil konnte nicht geladen werden · Dogear",
      heading: "Profil konnte nicht geladen werden",
      body: "Dogear ist gerade nicht erreichbar. Der Link funktioniert weiter: Versuch es gleich noch einmal.",
    },
  },
  resetPassword: {
    title: "Neues Passwort festlegen · Dogear",
    description: "Setz dein Dogear-Passwort in der App zurück.",
    heading: "Neues Passwort in der App festlegen",
    body: "Öffne den Link aus der E-Mail auf dem Gerät, auf dem die Dogear-App installiert ist. Die App öffnet sich und fragt nach deinem neuen Passwort.",
    noApp: "Du hast die App noch nicht? Installier sie auf deinem Handy oder Tablet und öffne den Link aus der E-Mail dort noch einmal. Er gilt 24 Stunden ab dem Versand der E-Mail.",
  },
  legal: {
    updated: "Stand: Dezember 2026",
    email: "E-Mail",
    phone: "Telefon",
    impressum: {
      title: "Impressum · Dogear",
      heading: "Impressum",
      description: "Wer Dogear betreibt und wie Sie den Betreiber erreichen, nach § 5 Digitale-Dienste-Gesetz (DDG).",
    },
    privacy: {
      title: "Datenschutzerklärung · Dogear",
      heading: "Datenschutzerklärung",
      description:
        "Welche Daten die Dogear-App und usedogear.com verarbeiten, wozu, wie lange, welche Dienste beteiligt sind und welche Rechte Sie haben.",
    },
  },
};

export const copy: Record<Language, Copy> = { en, de };
