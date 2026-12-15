"""Offline provenance prototype, using only the Python standard library.

Inputs are listed from the caller's low to high priority. Observations do
not prove true runtime load order or authorship.
"""
import argparse
import json
import re
import zipfile
from pathlib import Path


def scan(paths):
    species, forms, changes, errors = {}, {}, {}, []
    for path in paths:
        source = Path(path).name
        with zipfile.ZipFile(path) as archive:
            for entry in sorted(archive.namelist()):
                match = re.fullmatch(r"data/([^/]+)/(species|species_additions)/(.+)\.json", entry)
                if not match:
                    continue
                namespace, kind, key = match.groups()
                try:
                    data = json.loads(archive.read(entry))
                    if not isinstance(data, dict):
                        raise ValueError("not a JSON object")
                    target = data.get("target") if kind == "species_additions" else namespace + ":" + key.rsplit("/", 1)[-1]
                    if not isinstance(target, str):
                        raise ValueError("missing target")
                    if ":" not in target:
                        target = "cobblemon:" + target
                    record = {"source": source, "path": entry}
                    if kind == "species":
                        species.setdefault(target, []).append(record)
                    else:
                        changes.setdefault(target, []).append(record)
                    for form in data.get("forms") or []:
                        if not isinstance(form, dict) or not isinstance(form.get("name"), str):
                            continue
                        forms.setdefault(target + "#" + form["name"].casefold(), []).append(
                            dict(record, aspects=form.get("aspects", []))
                        )
                except (ValueError, TypeError, KeyError) as exc:
                    errors.append({"source": source, "path": entry, "error": str(exc)})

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
        "warning": "Observations are not verified authorship. Runtime pack order, code-defined forms, models and spawn origins are not yet indexed.",
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archives", nargs="+")
    parser.add_argument("-o", "--output", required=True)
    args = parser.parse_args()
    result = scan(args.archives)
    Path(args.output).write_text(json.dumps(result, indent=2, ensure_ascii=False), encoding="utf-8")
    print({key: len(value) for key, value in result.items() if isinstance(value, (dict, list))})
