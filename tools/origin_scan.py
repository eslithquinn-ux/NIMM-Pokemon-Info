"""Scan low-to-high priority archives for observed Cobblemon definition sources."""
import argparse
import json
import re
import zipfile
from pathlib import Path

RESOURCE = re.compile(r"data/([a-z0-9_.-]+)/(species|species_additions)/([a-z0-9_./-]+)\.json")
IDENTIFIER = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")


def scan(paths):
    species, forms, changes, errors = {}, {}, {}, []
    for path in paths:
        source = Path(path).name
        try:
            with zipfile.ZipFile(path) as archive:
                matches = ((entry, RESOURCE.fullmatch(entry.filename)) for entry in archive.infolist())
                for entry, match in sorted(((e, m) for e, m in matches if m), key=lambda x: x[0].filename):
                    namespace, kind, key = match.groups()
                    if namespace == "pixelmon":
                        continue
                    record = {"source": source, "path": entry.filename}
                    try:
                        data = json.loads(archive.read(entry))
                        if not isinstance(data, dict):
                            raise ValueError("not a JSON object")
                        if kind == "species":
                            target = namespace + ":" + key.rsplit("/", 1)[-1]
                        else:
                            target = data.get("target")
                            if not isinstance(target, str):
                                raise ValueError("missing target")
                            target = target.lower()
                            if ":" not in target:
                                target = "cobblemon:" + target
                        if not IDENTIFIER.fullmatch(target):
                            raise ValueError("invalid identifier")
                        entries = data.get("forms", [])
                        if not isinstance(entries, list):
                            raise ValueError("forms must be an array")
                        (species if kind == "species" else changes).setdefault(target, []).append(record)
                        for form in entries:
                            name = form.get("name") if isinstance(form, dict) else None
                            if not isinstance(name, str) or not name.strip() or re.search(r"[\x00-\x1f\x7f-\x9f]", name):
                                errors.append(dict(record, error="invalid form name"))
                                continue
                            forms.setdefault(target + "#" + name.lower(), []).append(
                                dict(record, aspects=form.get("aspects", []))
                            )
                    except (ValueError, KeyError, RuntimeError, OSError, zipfile.BadZipFile) as exc:
                        errors.append(dict(record, error=str(exc)))
        except (OSError, zipfile.BadZipFile) as exc:
            errors.append({"source": source, "error": str(exc)})

    def summary(mapping):
        return {
            key: {"first_observed": values[0]["source"],
                  "last_observed": values[-1]["source"],
                  "definitions": values}
            for key, values in sorted(mapping.items())
        }
    return {
        "species": summary(species),
        "forms": summary(forms),
        "species_additions": changes,
        "errors": errors,
        "warning": "Observations cannot establish authorship, active overrides, code-defined forms, models or spawn origins.",
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archives", nargs="+")
    parser.add_argument("-o", "--output", required=True)
    args = parser.parse_args()
    result = scan(args.archives)
    Path(args.output).write_text(json.dumps(result, indent=2, ensure_ascii=False), encoding="utf-8")
    print({key: len(value) for key, value in result.items() if isinstance(value, (dict, list))})
    if result["errors"]:
        raise SystemExit(1)
