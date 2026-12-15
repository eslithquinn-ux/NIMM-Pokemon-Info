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


    def test_nested_paths_layers_and_custom_targets(self):
        with tempfile.TemporaryDirectory() as d:
            base = self.make_archive(d, "base.jar", {
                "data/nimm/species/generation1/fox.json": {},
                "data/pixelmon/species/ignored.json": {},
                "assets/nimm/species/client.json": {},
            })
            pack = self.make_archive(d, "override.zip", {
                "data/nimm/species/generation1/fox.json": {},
                "data/mod/species_additions/nested/patch.json": {
                    "target": "Nimm:Fox", "forms": [{"name": "Mega-X", "aspects": ["mega_x"]}]},
                "data/mod/species_additions/moves.json": {"target": "Eevee"},
            })
            result = scan([base, pack])
            self.assertEqual(list(result["species"]), ["nimm:fox"])
            self.assertEqual(result["species"]["nimm:fox"]["last_observed"], "override.zip")
            self.assertEqual(result["forms"]["nimm:fox#mega-x"]["definitions"][0]["aspects"], ["mega_x"])
            self.assertIn("cobblemon:eevee", result["species_additions"])
            self.assertEqual(result["errors"], [])

    def test_bad_archive_and_bad_siblings_do_not_hide_valid_forms(self):
        with tempfile.TemporaryDirectory() as d:
            path = self.make_archive(d, "mixed.jar", {
                "data/mod/species/base.json": {"forms": [None, {"name": " "}, {"name": "Straße"}]},
                "data/mod/species_additions/bad.json": {"target": "foo:bar:bad"},
                "data/mod/species/broken.json": {"forms": {}},
            })
            result = scan([Path(d) / "missing.zip", path])
            self.assertEqual(list(result["forms"]), ["mod:base#straße"])
            self.assertEqual(len(result["errors"]), 5)


if __name__ == "__main__":
    unittest.main()
