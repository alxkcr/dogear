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
