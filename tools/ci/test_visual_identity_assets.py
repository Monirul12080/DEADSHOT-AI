import json
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "source-overlay" / "app" / "src" / "main"


class VisualIdentityAssetTests(unittest.TestCase):
    def test_exact_selected_logo_and_orb_assets_are_present(self):
        logo = APP / "res" / "drawable-nodpi" / "deadshot_logo4.jpg"
        orb = APP / "res" / "drawable-nodpi" / "deadshot_orb10.jpg"
        self.assertTrue(logo.is_file())
        self.assertTrue(orb.is_file())
        self.assertTrue(logo.read_bytes().startswith(bytes.fromhex("ffd8ff")))
        self.assertTrue(orb.read_bytes().startswith(bytes.fromhex("ffd8ff")))

    def test_visual_identity_manifest_matches_selected_assets(self):
        manifest = APP / "assets" / "ui" / "deadshot_visual_identity.json"
        identity = json.loads(manifest.read_text(encoding="utf-8"))["visual_identity"]
        self.assertEqual("Logo #4", identity["app_icon"]["selected"])
        self.assertEqual("Orb #10", identity["master_brain"]["selected"])
        self.assertEqual(
            "res/drawable-nodpi/deadshot_orb10.jpg",
            identity["master_brain"]["asset"],
        )
        self.assertEqual("Background #6", identity["home_background"]["selected"])

    def test_background_and_mobile_home_selections_are_distinct(self):
        manifest = APP / "assets" / "ui" / "deadshot_visual_identity.json"
        identity = json.loads(manifest.read_text(encoding="utf-8"))["visual_identity"]

        background = identity["home_background"]
        mobile_home = identity["mobile_home"]

        self.assertEqual("Background #6", background["selected"])
        self.assertIn("holographic Earth", background["motif"])
        self.assertIn("projection platform", background["motif"])
        self.assertNotIn("asset", background)

        self.assertEqual("Home Screen UI #6", mobile_home["selected"])
        self.assertIn("hooded sentinel", mobile_home["motif"])
        self.assertNotEqual(background["selected"], mobile_home["selected"])

    def test_launcher_uses_the_exact_logo4_resource(self):
        launcher = APP / "res" / "mipmap-anydpi-v26" / "ic_launcher.xml"
        foreground = APP / "res" / "drawable" / "deadshot_launcher_foreground.xml"
        self.assertIn("@drawable/deadshot_logo4", launcher.read_text(encoding="utf-8"))
        self.assertIn("@drawable/deadshot_logo4", foreground.read_text(encoding="utf-8"))

    def test_runtime_orb_displays_exact_orb10_resource(self):
        source = APP / "java" / "com" / "deadshot" / "ai" / "DeadshotOrb.kt"
        self.assertIn("R.drawable.deadshot_orb10", source.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
