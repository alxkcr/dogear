import gzip, json, os, random, sys

CACHE, OUT = sys.argv[1], sys.argv[2]
TOP = int(sys.argv[3]) if len(sys.argv) > 3 else 1000
PROMOTED_ALIAS = "/works/OL99999990W"
PROMOTED_CHAIN = "/works/OL99999991W"
AUTHOR_ALIAS = "/authors/OL99999992A"
rng = random.Random(8)


def load(name):
    path = os.path.join(CACHE, name)
    if not os.path.exists(path):
        return None
    with open(path) as f:
        return json.load(f)


def wid(key):
    return key.split("/")[-1]


def modified(record):
    lm = record.get("last_modified")
    if isinstance(lm, dict):
        return lm.get("value", "2026-11-30T00:00:00")
    return "2026-11-30T00:00:00"


COMMON = ["type", "key", "revision", "latest_revision", "created", "last_modified"]
KEEP = {
    "/type/work": COMMON + ["title", "subtitle", "authors", "description", "subjects", "covers", "first_publish_date"],
    "/type/edition": COMMON + ["title", "subtitle", "authors", "works", "publishers", "publish_date", "isbn_10",
                               "isbn_13", "languages", "number_of_pages", "physical_format", "covers"],
    "/type/author": COMMON + ["name", "personal_name", "bio", "birth_date", "death_date"],
    "/type/redirect": COMMON + ["location"],
}


def trim(record):
    kept = {k: v for k, v in record.items() if k in KEEP[record["type"]["key"]]}
    if isinstance(kept.get("subjects"), list):
        kept["subjects"] = kept["subjects"][:10]
    if isinstance(kept.get("covers"), list):
        kept["covers"] = kept["covers"][:3]
    if isinstance(kept.get("description"), str):
        kept["description"] = kept["description"][:500]
    elif isinstance(kept.get("description"), dict):
        kept["description"]["value"] = kept["description"].get("value", "")[:500]
    return kept


def line(record):
    return "\t".join([record["type"]["key"], record["key"], str(record.get("revision", 1)), modified(record),
                      json.dumps(trim(record), ensure_ascii=False)])


def author_keys(work):
    keys = []
    for a in work.get("authors", []):
        ref = a.get("author")
        key = ref.get("key") if isinstance(ref, dict) else ref
        if key:
            keys.append(key)
    return keys


docs = load("search-0.json")["docs"] + load("search-1.json")["docs"]
works, editions = {}, {}
for d in docs:
    w = load(f"work-{wid(d['key'])}.json")
    if not w or w.get("type", {}).get("key") != "/type/work" or not w.get("title"):
        continue
    works[w["key"]] = (d, w)
    e = load(f"editions-{wid(d['key'])}.json") or {}
    editions[w["key"]] = [x for x in e.get("entries", []) if x.get("type", {}).get("key") == "/type/edition"]

ordered = [k for k in (d["key"] for d in docs) if k in works]
top, extras = ordered[:TOP], ordered[TOP:]
promoted = extras[0]
author_target_work = top[1]

redirect_lines, author_records = [], {}
for key in sorted({a for _, w in works.values() for a in author_keys(w)}):
    a = load(f"author-{wid(key)}.json")
    if not a:
        continue
    if a.get("type", {}).get("key") == "/type/redirect":
        redirect_lines.append(line(a))
        t = load(f"author-{wid(a['location'])}.json")
        if t and t.get("type", {}).get("key") == "/type/author":
            author_records[t["key"]] = t
    elif a.get("type", {}).get("key") == "/type/author":
        author_records[a["key"]] = a

w = works[author_target_work][1]
real_author = author_keys(w)[0]
w["authors"][0] = {"type": {"key": "/type/author_role"}, "author": {"key": AUTHOR_ALIAS}}


def redirect(source, target):
    return line({"key": source, "type": {"key": "/type/redirect"}, "location": target, "revision": 1,
                 "last_modified": {"type": "/type/datetime", "value": "2026-11-01T00:00:00.000000"}})


redirect_lines += [redirect(PROMOTED_ALIAS, promoted), redirect(PROMOTED_CHAIN, PROMOTED_ALIAS),
                   redirect(AUTHOR_ALIAS, real_author)]
if editions[promoted]:
    editions[promoted][0]["works"] = [{"key": PROMOTED_ALIAS}]

shelves = ["Want to Read"] * 6 + ["Already Read"] * 3 + ["Currently Reading"] * 2 + ["Stopped Reading"]


def date():
    return f"{rng.randint(2018, 2026)}-{rng.randint(1, 12):02d}-{rng.randint(1, 28):02d}"


def edition_ref(work_key):
    eds = editions.get(work_key) or []
    if eds and rng.random() < 0.6:
        return rng.choice(eds)["key"]
    return "\\N"


reading_log, ratings = [], []
for key in top:
    d = works[key][0]
    for _ in range(max(2, d.get("readinglog_count", 0) // 200)):
        reading_log.append((date(), f"{key}\t{edition_ref(key)}\t{rng.choice(shelves)}"))
    for _ in range(d.get("ratings_count", 0) // 20):
        ratings.append((date(), f"{key}\t{edition_ref(key)}\t{rng.choice([3, 4, 4, 5, 5])}"))
for key in extras:
    reading_log.append((date(), f"{key}\t\\N\tWant to Read"))
for alias in (PROMOTED_ALIAS, PROMOTED_CHAIN):
    for _ in range(300):
        reading_log.append((date(), f"{alias}\t\\N\tWant to Read"))

os.makedirs(OUT, exist_ok=True)


def write(name, lines):
    with gzip.open(os.path.join(OUT, name), "wt", encoding="utf-8", compresslevel=9) as f:
        for l in lines:
            f.write(l + "\n")


def by_date(rows):
    return [f"{text}\t{d}" for d, text in sorted(rows)]


write("ol_dump_reading-log_latest.txt.gz", by_date(reading_log))
write("ol_dump_ratings_latest.txt.gz", by_date(ratings))
write("ol_dump_redirects_latest.txt.gz", sorted(redirect_lines, key=lambda l: l.split("\t")[1]))
write("ol_dump_works_latest.txt.gz", sorted((line(w) for _, w in works.values()), key=lambda l: l.split("\t")[1]))
write("ol_dump_authors_latest.txt.gz", sorted((line(a) for a in author_records.values()), key=lambda l: l.split("\t")[1]))
write("ol_dump_editions_latest.txt.gz",
      sorted((line(e) for eds in editions.values() for e in eds), key=lambda l: l.split("\t")[1]))

counts = {}
for _, text in reading_log + ratings:
    k = text.split("\t")[0]
    k = {PROMOTED_CHAIN: promoted, PROMOTED_ALIAS: promoted}.get(k, k)
    counts[k] = counts.get(k, 0) + 1
ranked = sorted(counts, key=lambda k: (-counts[k], int(wid(k)[2:-1])))
selected = ranked[:TOP]
print(json.dumps({
    "works": len(works), "top": len(top), "extras": len(extras),
    "selected": len(selected),
    "first": [(k, works[k][1]["title"]) for k in ranked[:3]],
    "promoted": (promoted, works[promoted][1]["title"], ranked.index(promoted) + 1),
    "dropped": [(k, works[k][1]["title"]) for k in ranked[TOP:TOP + 3]],
    "author_redirect_work": (author_target_work, w["title"], real_author,
                             author_records.get(real_author, {}).get("name")),
    "editions": sum(len(e) for e in editions.values()),
    "selected_editions": sum(len(editions[k]) for k in selected),
    "authors": len(author_records),
    "reading_log": len(reading_log), "ratings": len(ratings), "redirects": len(redirect_lines),
}, indent=1, ensure_ascii=False))
