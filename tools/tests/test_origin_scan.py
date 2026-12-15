import io
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from tools.origin_scan import scan


class ScannerTests(unittest.TestCase):
    def make_archive(self, folder, name, entries):
        path = Path(folder) / name
        with zipfile.ZipFile(path, "w") as archive:
            for key, data in entries.items():
                archive.writestr(key, json.dumps(data))
        return path

    def test_records_species_and_form_source(self):
        with tempfile.TemporaryDirectory() as d:
            base = self.make_archive(d, "base.jar", {
                "data/cobblemon/species/lucario.json": {"forms": []},
            })
            addon = self.make_archive(d, "mega.jar", {
                "data/cobblemon/species_additions/lucario_mega.json": {
                    "target": "lucario",
                    "forms": [{"name": "Mega", "aspects": ["mega"]}],
                }
            })
            result = scan([base, addon])
            self.assertEqual(result["species"]["cobblemon:lucario"]["first_observed"], "base.jar")
            self.assertEqual(result["forms"]["cobblemon:lucario#mega"]["first_observed"], "mega.jar")
            self.assertEqual(result["errors"], [])

    def test_invalid_addition_reported(self):
        with tempfile.TemporaryDirectory() as d:
            path = self.make_archive(d, "broken.zip", {
                "data/cobblemon/species_additions/broken.json": {"forms": []},
            })
            result = scan([path])
            self.assertEqual(len(result["errors"]), 1)


if __name__ == "__main__":
    unittest.main()
