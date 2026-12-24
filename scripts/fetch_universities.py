import json
import os
from datetime import datetime, timezone

DATA_PATH = os.path.join("data", "universities.json")

def main():
    os.makedirs("data", exist_ok=True)
    if os.path.exists(DATA_PATH):
        with open(DATA_PATH, "r", encoding="utf-8") as f:
            payload = json.load(f)
    else:
        payload = {"items": []}

    items = payload.get("items", [])
    payload["updated_at"] = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    payload["count"] = len(items)

    with open(DATA_PATH, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)

    print(f"Updated {DATA_PATH} with {len(items)} items.")

if __name__ == "__main__":
    main()
