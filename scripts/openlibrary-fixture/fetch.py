import json, os, sys, time, urllib.request, urllib.error

CACHE = sys.argv[1]
BASE = "https://openlibrary.org"
UA = "dogear/1.0"
last = [0.0]


def get(path, name):
    target = os.path.join(CACHE, name)
    if os.path.exists(target):
        with open(target) as f:
            return json.load(f)
    for attempt in range(6):
        wait = 0.5 - (time.time() - last[0])
        if wait > 0:
            time.sleep(wait)
        last[0] = time.time()
        try:
            req = urllib.request.Request(BASE + path, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=30) as r:
                data = json.load(r)
            with open(target, "w") as f:
                json.dump(data, f)
            return data
        except urllib.error.HTTPError as e:
            if e.code == 404:
                return None
            time.sleep(5 * (attempt + 1))
        except Exception:
            time.sleep(5 * (attempt + 1))
    print("giving up", path, flush=True)
    return None


fields = "key,title,author_key,readinglog_count,ratings_count"
docs = get(f"/search.json?q=language:eng&sort=readinglog&limit=1000&offset=0&fields={fields}", "search-0.json")["docs"]
docs += get(f"/search.json?q=language:eng&sort=readinglog&limit=100&offset=1000&fields={fields}", "search-1.json")["docs"]
authors = set()
for i, d in enumerate(docs):
    wid = d["key"].split("/")[-1]
    work = get(f"/works/{wid}.json", f"work-{wid}.json")
    get(f"/works/{wid}/editions.json?limit=3", f"editions-{wid}.json")
    if work:
        for a in work.get("authors", []):
            ref = a.get("author")
            key = ref.get("key") if isinstance(ref, dict) else ref
            if key:
                authors.add(key.split("/")[-1])
    if i % 50 == 0:
        print("works", i, flush=True)
for i, aid in enumerate(sorted(authors)):
    a = get(f"/authors/{aid}.json", f"author-{aid}.json")
    if a and a.get("type", {}).get("key") == "/type/redirect":
        tid = a["location"].split("/")[-1]
        get(f"/authors/{tid}.json", f"author-{tid}.json")
    if i % 50 == 0:
        print("authors", i, flush=True)
print("done", flush=True)
